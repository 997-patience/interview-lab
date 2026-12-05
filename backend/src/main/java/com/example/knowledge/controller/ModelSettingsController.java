package com.example.knowledge.controller;

import com.example.knowledge.pojo.ModelSettingsRequest;
import com.example.knowledge.pojo.ModelSettingsView;
import com.example.knowledge.service.ModelSettingsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings/model")
public class ModelSettingsController {

    @Autowired
    private ModelSettingsService modelSettingsService;

    @Autowired
    private ModelSettingsRequestGuard requestGuard;

    @GetMapping
    public ModelSettingsView get(HttpServletRequest request) {
        requestGuard.requireLocalRequest(request);
        return modelSettingsService.view();
    }

    @PutMapping
    public ModelSettingsView update(HttpServletRequest request, @RequestBody ModelSettingsRequest body) {
        requestGuard.requireLocalRequest(request);
        return modelSettingsService.save(body.baseUrl(), body.model(), body.apiKey(), body.enabled());
    }

    @DeleteMapping
    public ModelSettingsView delete(HttpServletRequest request) {
        requestGuard.requireLocalRequest(request);
        return modelSettingsService.clear();
    }
}
