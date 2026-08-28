package com.tripapp.backend.chat;

import java.util.HashMap;
import java.util.Map;

public class LeetSpeakTranslator {

	private static final Map<Character, Character> leetMap = new HashMap<>();

	static {
		leetMap.put('1', 'i');
		leetMap.put('!', 'i');
		leetMap.put('3', 'e');
		leetMap.put('4', 'a');
		leetMap.put('@', 'a');
		leetMap.put('5', 's');
		leetMap.put('7', 't');
		leetMap.put('0', 'o');
		leetMap.put('$', 's');
		leetMap.put('(', 'c');
	}

	public static String normalize(String input) {
		if (input == null) return "";
		StringBuilder sb = new StringBuilder();

		for (char c : input.toCharArray()) {
			if (leetMap.containsKey(c)) {
				sb.append(leetMap.get(c));
			} else {
				sb.append(Character.toLowerCase(c));
			}
		}
		return sb.toString();
	}
}