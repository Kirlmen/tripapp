package com.tripapp.backend.social.friendship;

import com.tripapp.backend.auth.security.ProviderID;

public record ResponseFriendshipDto(
		@ProviderID String user1,
		@ProviderID String user2,
		FriendshipStatus status
) {
}
