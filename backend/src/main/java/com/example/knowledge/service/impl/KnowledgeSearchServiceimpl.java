package com.example.knowledge.service.impl;

import com.example.knowledge.cache.KnowledgeSearchCache;
import com.example.knowledge.mapper.DocumentMapper;
import com.example.knowledge.pojo.KnowledgeSource;
import com.example.knowledge.service.KnowledgeSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class KnowledgeSearchServiceimpl implements KnowledgeSearchService {
    private static final Pattern WORDS = Pattern.compile("[a-z0-9_+#.]+|[\\p{IsHan}]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAN_WORD = Pattern.compile("[\\p{IsHan}]+");

    @Autowired
    private DocumentMapper documentMapper;

    @Autowired
    private KnowledgeSearchCache knowledgeSearchCache;

    @Override
    public List<KnowledgeSource> search(String question) {
        return knowledgeSearchCache.getOrLoad(question, () -> rankChunks(terms(question)));
    }

    private List<KnowledgeSource> rankChunks(Set<String> queryTerms) {
        if (queryTerms.isEmpty()) {
            return List.of();
        }
        return documentMapper.findAllChunks().stream()
                .map(chunk -> {
                    Set<String> chunkTerms = terms(chunk.content());
                    long matches = queryTerms.stream().filter(chunkTerms::contains).count();
                    double score = (double) matches / queryTerms.size();
                    return new KnowledgeSource(chunk.documentId(), chunk.documentName(), chunk.number(),
                            chunk.content(), score);
                })
                .filter(source -> source.score() > 0)
                .sorted(Comparator.comparingDouble(KnowledgeSource::score).reversed())
                .limit(3)
                .toList();
    }

    private Set<String> terms(String text) {
        Set<String> result = new HashSet<>();
        var matcher = WORDS.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String word = matcher.group();
            if (HAN_WORD.matcher(word).matches()) {
                if (word.length() == 1) {
                    result.add(word);
                } else {
                    for (int i = 0; i < word.length() - 1; i++) {
                        result.add(word.substring(i, i + 2));
                    }
                }
            } else if (word.length() > 1) {
                result.add(word);
            }
        }
        return result;
    }
}
