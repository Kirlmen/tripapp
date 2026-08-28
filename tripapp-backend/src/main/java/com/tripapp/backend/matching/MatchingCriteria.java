package com.tripapp.backend.matching;

import lombok.Builder;

/**
 * Configuration record defining weights for matching algorithm features.
 * <p>
 * Each weight represents the importance of a feature in the overall compatibility score.
 * All component scores are normalized to [0, 1] before being multiplied by their weight.
 * <p>
 * <strong>Default Configuration:</strong>
 * <ul>
 *   <li><strong>dateWeight (0.30)</strong>: Date overlap is most important - users want to meet at same time</li>
 *   <li><strong>languageWeight (0.20)</strong>: Communication is critical for travel companionship</li>
 *   <li><strong>ageWeight (0.20)</strong>: Age compatibility affects shared interests and energy levels</li>
 *   <li><strong>travelerStyleWeight (0.15)</strong>: Matching travel preferences (Adventure, Budget, Luxury, etc.)</li>
 *   <li><strong>interestWeight (0.15)</strong>: Shared hobbies and activities</li>
 *   <li><strong>relationshipNegativity (0.40)</strong>: Penalty weight for blocked/rejected/deleted relationships</li>
 * </ul>
 * <p>
 * <strong>Note:</strong> Weights should ideally sum to ~1.0 for interpretability, but this is not enforced.
 * The relationshipNegativity is a penalty applied via subtraction, not part of the additive weights.
 *
 * @param dateWeight weight for date overlap score [0.0, 1.0]
 * @param travelerStyleWeight weight for traveler style similarity [0.0, 1.0]
 * @param languageWeight weight for language compatibility [0.0, 1.0]
 * @param ageWeight weight for age compatibility [0.0, 1.0]
 * @param interestWeight weight for interest similarity [0.0, 1.0]
 * @param relationshipNegativity penalty weight for negative relationships (typically 0.40)
 * @author Volkan Bayrak
 */
@Builder
public record MatchingCriteria(
		double dateWeight,
		double travelerStyleWeight,
		double languageWeight,
		double ageWeight,
		double interestWeight,
		double relationshipNegativity
		) {

	public final static MatchingCriteria DEFAULT = MatchingCriteria.builder()
			.dateWeight(0.30)
			.travelerStyleWeight(0.15)
			.languageWeight(0.20)
			.ageWeight(0.20)
			.interestWeight(0.15)
			.relationshipNegativity(0.40)
			.build();
}
