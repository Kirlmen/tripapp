package com.tripapp.backend.social.friendship;

import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.UsersMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for FriendshipService.
 * Verifies business rules: self-request prevention, block checks, and reciprocal-pending auto-accept.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FriendshipServiceTest {

    @Mock private FriendshipRepository friendshipRepository;
    @Mock private UserService userService;
    @Mock private UsersMapper usersMapper;
    @Mock private EntityManager entityManager;
    @Mock private CacheManager cacheManager;
    @Mock private Cache cache;

    private FriendshipService friendshipService;

    @BeforeEach
    void setUp() {
        when(cacheManager.getCache(AppConstants.FRIENDSLIST_CACHE_NAME)).thenReturn(cache);
        friendshipService = new FriendshipService(
                friendshipRepository, userService, usersMapper, entityManager, cacheManager);
    }

    // ------------------------------------------------------------------ //
    //  TEST 1 – A user cannot send a friend request to themselves
    // ------------------------------------------------------------------ //
    @Test
    void sendFriendRequest_SameUser_ShouldThrowGeneralException() {
        // Arrange
        String userId = "user-123";

        // Act & Assert
        assertThrows(GeneralException.class,
                () -> friendshipService.sendFriendRequest(userId, userId),
                "Sending a friend request to yourself should throw GeneralException");
    }

    // ------------------------------------------------------------------ //
    //  TEST 2 – Sending a request to a user who blocked you throws exception
    // ------------------------------------------------------------------ //
    @Test
    void sendFriendRequest_BlockedByReceiver_ShouldThrowGeneralException() {
        // Arrange
        String sender   = "user-A";
        String receiver = "user-B";

        // Receiver has blocked sender
        when(friendshipRepository.isBlockedBy(receiver, sender)).thenReturn(true);

        // Act & Assert
        assertThrows(GeneralException.class,
                () -> friendshipService.sendFriendRequest(sender, receiver),
                "Sending a friend request to someone who blocked you should throw GeneralException");
    }

    // ------------------------------------------------------------------ //
    //  TEST 3 – Reciprocal pending requests auto-accept both users
    // ------------------------------------------------------------------ //
    @Test
    void sendFriendRequest_ReciprocalPending_ShouldAutoAcceptBoth() {
        // Arrange
        String sender   = "user-A";
        String receiver = "user-B";

        // B already sent A a pending request
        Friendship reciprocalPending = new Friendship();
        reciprocalPending.setId(new FriendshipId(receiver, sender));
        reciprocalPending.setStatus(FriendshipStatus.PENDING);

        when(friendshipRepository.isBlockedBy(receiver, sender)).thenReturn(false);
        when(friendshipRepository.findById(new FriendshipId(sender, receiver)))
                .thenReturn(Optional.empty());
        when(friendshipRepository.findById(new FriendshipId(receiver, sender)))
                .thenReturn(Optional.of(reciprocalPending));
        when(friendshipRepository.save(any())).thenReturn(reciprocalPending);

        // Act
        friendshipService.sendFriendRequest(sender, receiver);

        // Assert – the reciprocal record must be saved with ACCEPTED status
        verify(friendshipRepository, times(1)).save(argThat(f ->
                f.getStatus() == FriendshipStatus.ACCEPTED));
    }
}



