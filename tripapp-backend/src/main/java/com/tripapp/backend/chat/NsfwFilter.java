package com.tripapp.backend.chat;

import com.tripapp.backend.shared.constants.AppConstants;
import org.springframework.cache.Cache;
import org.springframework.cache.Cache.ValueWrapper;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

@Component
public class NsfwFilter {
	Cache nsfwFilterCache;
	Set<String> nsfwHashSet;

	public NsfwFilter(CacheManager cacheManager) {
		this.nsfwFilterCache = cacheManager.getCache(AppConstants.NSFW_FILTER_CACHE_NAME);
		loadWordList("en.txt");
		ValueWrapper valueWrapper = nsfwFilterCache.get("en");
		if (valueWrapper != null && valueWrapper.get() instanceof Set) {
			@SuppressWarnings("unchecked")
			Set<String> cached = (Set<String>) valueWrapper.get();
			nsfwHashSet = cached;
		} else {
			nsfwHashSet = new HashSet<>();
		}
	}

	private void loadWordList(String filename){
		try(InputStream is = getClass().getResourceAsStream("/nsfw-words/" + filename)){
			if (is == null) {
				throw new RuntimeException("Resource not found: " + filename);
			}
			try (BufferedReader reader = new BufferedReader(
					new InputStreamReader(is, StandardCharsets.UTF_8))) {

				String line;
				Set<String> wordsSet = new HashSet<>();
				while ((line = reader.readLine()) != null) {
					// simple trimming to remove whitespace
					String cleanWord = line.trim();
					if (!cleanWord.isEmpty()) {
						wordsSet.add(cleanWord);
					}
				}
				nsfwFilterCache.put("en", wordsSet);
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		}

	}
	//todo: connected words such "heyasshole" not detected.
	public String clean(String input) {
		String normalized = LeetSpeakTranslator.normalize(input);

		String[] words = normalized.split("\\s+");
		String result = input;

		for (String word : words) {
			String cleanWord = word.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();

			if (!cleanWord.isEmpty() && nsfwHashSet.contains(cleanWord)) {
				String asterisks = "*".repeat(cleanWord.length());
				result = result.replaceAll("(?i)\\b" + word.replaceAll("[^a-zA-Z0-9]", "\\\\$0") + "\\b", asterisks);
			}
		}
		return result;
	}
}
