package com.tripapp.backend.shared.util;

import com.tripapp.backend.trips.Trips;
import com.tripapp.backend.users.Users;

import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;

/**
 * @author Volkan Bayrak
 */
public class TripappUtility {
	static Random random = new Random();

	/**
	 * Calculates the number of overlapping days between two trips.
	 * If either trip has null dates, returns 0. If trips don't overlap, returns 0.
	 *
	 * @param t1 The first trip to compare
	 * @param t2 The second trip to compare
	 * @return The number of days that overlap between the two trips (inclusive), or 0 if no overlap
	 */
	public static long calculateMatchingDays(Trips t1, Trips t2) {
		if (t1.getStartDate() == null || t1.getEndDate() == null ||
				t2.getStartDate() == null || t2.getEndDate() == null) {
			return 0L;
		}
			long result = ChronoUnit.DAYS.between(
				t1.getStartDate().isAfter(t2.getStartDate()) ? t1.getStartDate() : t2.getStartDate(),
				t1.getEndDate().isBefore(t2.getEndDate()) ? t1.getEndDate() : t2.getEndDate());
		if (result < 0) {
			return 0;
		} else {
			return result + 1; //for off-by-one error.
		}
	}

	/**
	 * Calculates the age of a user based on their date of birth.
	 * Uses the current date to determine the age in years.
	 *
	 * @param user The user entity containing the date of birth
	 * @return The calculated age in years
	 */
	public static int calculateAge(Users user){
		LocalDate currentDate = LocalDate.now();
		return Period.between(user.getDateOfBirth(), currentDate).getYears();
	}

	/**
	 * Swaps two elements in a list at the specified indexes.
	 * Modifies the list in place.
	 *
	 * @param <T> The type of elements in the list
	 * @param list The list containing elements to swap
	 * @param indexA The index of the first element to swap
	 * @param indexB The index of the second element to swap
	 */
	public static <T> void swapIndexes(List<T> list, int indexA, int indexB){
		T temp = list.get(indexA);
		list.set(indexA, list.get(indexB));
		list.set(indexB, temp);
	}

	/**
	 * Shuffles the top elements of a list up to the specified limit using a random algorithm.
	 * Uses Fisher-Yates shuffle algorithm on the first 'limit + 1' elements.
	 *
	 * @param <T> The type of elements in the list
	 * @param list The list whose top elements should be shuffled
	 * @param limit The maximum index (inclusive) up to which elements should be shuffled (if size 10, limit 9)
	 * @return The same list instance with shuffled top elements
	 */
	public static <T> List<T> shuffleTopElements(List<T> list, int limit){
		List<T> shuffled = new java.util.ArrayList<>(list);
		// guard against limits bigger than the list size
		int effectiveLimit = Math.min(limit, shuffled.size() - 1);

		for (int i = effectiveLimit; i > 0; i--) {
			int swapPos = random.nextInt(i + 1); // inclusive 0..i
			swapIndexes(shuffled, i, swapPos);
		}
		return shuffled;
	}

	public static List<String> normalizeUserIds(String user1Id, String user2Id){
		String user1, user2;
		if(user1Id.compareTo(user2Id) < 0){
			user1 = user1Id;
			user2 = user2Id;
		}else {
			user1 = user2Id;
			user2 = user1Id;
		}
		return List.of(user1,user2);
	}
}
