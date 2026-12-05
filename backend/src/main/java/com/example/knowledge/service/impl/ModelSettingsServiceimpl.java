package com.example.knowledge.service.impl;

import com.example.knowledge.pojo.ModelSettingsView;
import com.example.knowledge.service.ModelSettingsService;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.jna.platform.win32.Crypt32Util;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Locally saved settings override the environment until they are cleared. */
@Service
public class ModelSettingsServiceimpl implements ModelSettingsService {
    private final Path path;
    private final ObjectMapper mapper;
    private final ChatModel environmentModel;
    private final String environmentBaseUrl;
    private final String environmentModelName;
    private final boolean environmentHasKey;
    private final String environmentKey;
    private volatile Active active;

    record SavedSettings(String baseUrl, String model, boolean enabled, String protectedKey, String protection) {
    }
    private record Active(SavedSettings settings, String key, ChatModel model) {
    }

    @Autowired
    public ModelSettingsServiceimpl(ObjectMapper mapper, ObjectProvider<ChatModel> models,
                         @Value("${app.model-settings-path:${user.home}/.interview-lab/model-settings.json}") String path,
                         @Value("${spring.ai.openai.base-url:https://api.openai.com}") String baseUrl,
                         @Value("${spring.ai.openai.chat.options.model:gpt-4o-mini}") String model,
                         @Value("${spring.ai.openai.api-key:unused}") String key) {
        this.path = Path.of(path).toAbsolutePath().normalize();
        this.mapper = mapper;
        this.environmentModel = models.getIfAvailable();
        this.environmentBaseUrl = baseUrl;
        this.environmentModelName = model;
        this.environmentHasKey = key != null && !key.isBlank() && !"unused".equals(key);
        this.environmentKey = environmentHasKey ? key : "";
        if (Files.exists(this.path)) {
            try {
                SavedSettings stored = mapper.readValue(this.path.toFile(), SavedSettings.class);
                String unprotected = unprotect(stored.protectedKey(), stored.protection());
                validate(stored.baseUrl(), stored.model(), unprotected, stored.enabled());
                this.active = activate(stored, unprotected);
            } catch (Exception e) {
                // Avoid exposing a key, local paths or provider details in logs or API responses.
                throw new IllegalStateException("读取本地模型配置失败，请检查配置文件权限或当前 Windows 用户");
            }
        }
    }

    @Override
    public ChatModel currentModel() {
        Active snapshot = active;
        return snapshot == null ? environmentModel : snapshot.model();
    }

    @Override
    public ModelSettingsView view() {
        Active snapshot = active;
        if (snapshot == null) {
            return new ModelSettingsView(environmentBaseUrl, environmentModelName,
                    environmentModel != null, environmentHasKey);
        }
        SavedSettings s = snapshot.settings();
        return new ModelSettingsView(s.baseUrl(), s.model(), s.enabled(), !snapshot.key().isBlank());
    }

    @Override
    public synchronized ModelSettingsView save(String baseUrl, String model, String apiKey, boolean enabled) {
        Active before = active;
        boolean suppliedKey = apiKey != null && !apiKey.isBlank();
        String existingKey = before == null ? environmentKey : before.key();
        String existingUrl = before == null ? environmentBaseUrl : before.settings().baseUrl();
        baseUrl = baseUrl == null ? "" : baseUrl.strip();
        if (!suppliedKey && !existingKey.isBlank() && !baseUrl.equals(existingUrl)) {
            throw bad("修改服务地址时，请重新输入该服务的 API Key");
        }
        String key = suppliedKey ? apiKey.strip() : existingKey;
        model = model == null ? "" : model.strip();
        validate(baseUrl, model, key, enabled);
        String protection = windows() ? "windows-dpapi" : "posix-file";
        try {
            String protectedKey = protect(key, protection);
            SavedSettings saved = new SavedSettings(baseUrl, model, enabled, protectedKey, protection);
            Active next = activate(saved, key);
            persist(saved);
            active = next;
            return view();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "模型设置保存失败，请检查本地文件权限");
        }
    }

    @Override
    public synchronized ModelSettingsView clear() {
        try {
            Files.deleteIfExists(path);
            active = null;
            return view();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "模型设置清除失败，请检查本地文件权限");
        }
    }

    private Active activate(SavedSettings s, String key) {
        ChatModel dynamic = null;
        if (s.enabled()) {
            OpenAiApi api = OpenAiApi.builder().baseUrl(s.baseUrl()).apiKey(key).build();
            dynamic = OpenAiChatModel.builder().openAiApi(api)
                    .defaultOptions(OpenAiChatOptions.builder().model(s.model()).build())
                    .retryTemplate(RetryTemplate.builder().maxAttempts(1).build()).build();
        }
        return new Active(s, key, dynamic);
    }

    private void validate(String baseUrl, String model, String key, boolean enabled) {
        if (baseUrl == null || baseUrl.isBlank() || baseUrl.length() > 2048 || model == null || model.isBlank()
                || model.length() > 200 || key == null || key.length() > 4096
                || key.chars().anyMatch(Character::isISOControl) || model.chars().anyMatch(Character::isISOControl)) {
            throw bad("请填写有效的服务地址和模型名称");
        }
        if (enabled && key.isBlank()) {
            throw bad("启用模型前请填写 API Key");
        }
        try {
            URI uri = URI.create(baseUrl);
            String host = uri.getHost();
            boolean local = host != null && (host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")
                    || host.equals("::1") || host.equals("[::1]"));
            if (host == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                    || !("https".equalsIgnoreCase(uri.getScheme()) || (local && "http".equalsIgnoreCase(uri.getScheme())))) {
                throw bad("服务地址须为 HTTPS，或使用本机 HTTP 地址，且不能包含账号、查询参数或片段");
            }
        } catch (IllegalArgumentException e) {
            throw bad("服务地址格式无效");
        }
    }

    private void persist(SavedSettings settings) throws IOException {
        Path parent = path.getParent();
        Files.createDirectories(parent);
        restrict(parent, true);
        Path temp = Files.createTempFile(parent, "model-settings-", ".tmp");
        try {
            restrict(temp, false);
            mapper.writeValue(temp.toFile(), settings);
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void restrict(Path path, boolean directory) throws IOException {
        PosixFileAttributeView posix = Files.getFileAttributeView(path, PosixFileAttributeView.class);
        if (posix != null) {
            Set<PosixFilePermission> permissions = directory
                    ? PosixFilePermissions.fromString("rwx------") : PosixFilePermissions.fromString("rw-------");
            posix.setPermissions(permissions);
            return;
        }
        AclFileAttributeView acl = Files.getFileAttributeView(path, AclFileAttributeView.class);
        if (acl == null) {
            throw new IOException("No supported file permission system");
        }
        UserPrincipal owner = Files.getOwner(path);
        AclEntry entry = AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(owner)
                .setPermissions(java.util.EnumSet.allOf(AclEntryPermission.class)).build();
        acl.setAcl(List.of(entry));
    }

    private static String protect(String key, String protection) {
        byte[] bytes = key.getBytes(StandardCharsets.UTF_8);
        if ("windows-dpapi".equals(protection)) {
            bytes = Crypt32Util.cryptProtectData(bytes);
        }
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static String unprotect(String key, String protection) {
        byte[] bytes = Base64.getDecoder().decode(key);
        if ("windows-dpapi".equals(protection) && windows()) {
            bytes = Crypt32Util.cryptUnprotectData(bytes);
        } else if (!"posix-file".equals(protection)) {
            throw new IllegalStateException("Unsupported key protection");
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static boolean windows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
