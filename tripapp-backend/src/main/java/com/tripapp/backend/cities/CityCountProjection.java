package com.tripapp.backend.cities;

/**
 * Projection interface for native queries returning city statistics.
 * Used for trending and popular cities queries.
 */
public interface CityCountProjection {
	String getCity();
	String getCountryCode();
	Integer getCount();
}

