# TripApp WebSocket API Documentation

**Version:** 3.0  
**Last Updated:** December 17, 2025  
**Target Platform:** iOS Frontend

---

## 🔌 Connection Architecture

**Single WebSocket Endpoint:** `wss://your-domain/api/ws`

TripApp uses **ONE WebSocket connection** for all real-time features:
- ✅ **Chat** (messages, presence updates)
- ✅ **Presence/Heartbeat** (online/offline status, keep-alive pings)
- ✅ **Location** (optional location updates via heartbeat)
- ✅ **Future features** (typing indicators, read receipts, notifications, etc.)

**Why single endpoint?**
- Reduces battery drain (no multiple persistent connections)
- Simplifies iOS background handling
- Reduces server resource usage
- Industry standard (Instagram, WhatsApp, Facebook use this pattern)

---

## 🔐 Authentication

**Method 1: Authorization Header (Recommended for iOS)**
```
Authorization: Bearer <your_jwt_token>
```

**Method 2: Query Parameter (Browser fallback)**
```
wss://api.tripapp.com/api/ws?token=<your_jwt_token>
```

**Connection Flow:**
1. Client initiates WebSocket handshake with JWT token
2. `JwtHandshakeInterceptor` validates token during handshake
3. If valid → Connection established, user principal stored in session
4. If invalid/missing → Connection rejected with HTTP 401

**Connection Errors:**
- Missing token → Rejected (HTTP 401)
- Invalid token → Rejected (HTTP 401)
- Expired token → Rejected (HTTP 401) - refresh token and reconnect

**Token Expiry During Active Connection:**
- Active WebSocket connections stay alive even if token expires
- New messages sent after token expiry will fail authorization
- Client should refresh token proactively before expiry

---

## 📡 STOMP Protocol

TripApp uses STOMP (Simple Text Oriented Messaging Protocol) over WebSocket.

**Message Types:**
- Client connects once to `/api/ws`
- Different features use different STOMP message destinations:
  - **Send (Client → Server):** `/app/chat.sendMessage`, `/app/presence.ping`
  - **Subscribe (Server → Client):** `/topic/chatroom.{id}`, `/topic/chatroom.{id}/presence`

**Server-Side Heartbeat:**
- Server sends STOMP heartbeat frames every 10 seconds
- Client must respond with heartbeat frames every 10 seconds
- Connection dropped if no heartbeat received for 30 seconds

**Client-Side Heartbeat (Presence):**
- Client sends `/app/presence.ping` every 10-15 seconds
- Keeps user marked as ONLINE in cache
- See [Presence/Heartbeat System](#presence-heartbeat-system) section

---

## 🌐 REST API Endpoints

These REST endpoints are used alongside WebSocket for chat functionality.

### 1. Create or Get Chatroom

**Endpoint:** `POST /api/chatrooms`

**Description:** Creates a new chatroom between two users, or returns existing chatroom if it already exists. User order is normalized (userA-userB == userB-userA).

**Headers:**
```
Authorization: Bearer <your_jwt_token>
Accept-Language: en  (or tr, de, pl)
```

**Request Body:**
```json
{
  "userAId": "000708.abc123.1234",
  "userBId": "000708.def456.5678"
}
```

**Success Response (200):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000"
}
```

**Error Responses:**

| Error Code | HTTP | Description | Action |
|------------|------|-------------|--------|
| `USER_NOT_FOUND` | 404 | One or both users don't exist | Show error |
| `CHAT_SELF_CHATROOM` | 400 | Cannot create chatroom with yourself | Block UI |
| `CHATROOM_CREATION_FAILED` | 500 | Failed to create chatroom | Retry |
| `VALIDATION_FAILED` | 400 | Invalid providerId format | Fix request |

---

### 2. Get Chat History

**Endpoint:** `GET /api/chatrooms/{chatroomId}/messages`

**Description:** Retrieves all messages from a chatroom. Only participants can access messages. Returns messages in chronological order (oldest first).

**⚠️ Important:** This endpoint AUTOMATICALLY marks messages as read when fetching. Validation happens once here, then mark-as-read uses JPA proxies (no extra queries).

**Headers:**
```
Authorization: Bearer <your_jwt_token>
Accept-Language: en  (or tr, de, pl)
```

**Path Parameters:**
- `chatroomId` (UUID): The unique identifier of the chatroom

**Success Response (200):**
```json
[
  {
    "id": 1,
    "senderId": "000708.abc123.1234",
    "content": "Hello!",
    "createdAt": "2025-12-08T10:30:00.000000+00:00"
  },
  {
    "id": 2,
    "senderId": "000708.def456.5678",
    "content": "Hi there!",
    "createdAt": "2025-12-08T10:31:00.000000+00:00"
  }
]
```

**Empty Response (No messages):**
```json
[]
```

**Error Responses:**

| Error Code | HTTP | Description | Action |
|------------|------|-------------|--------|
| `CHATROOM_NOT_FOUND` | 404 | Chatroom doesn't exist | Remove from local cache |
| `CHATROOM_NOT_PARTICIPANT` | 403 | You are not a participant | Remove from list, go back |
| `VALIDATION_FAILED` | 400 | Invalid chatroomId format | Fix request |

---

### 3. Get Chat Inbox

**Endpoint:** `GET /api/chatrooms`

**Description:** Retrieves all chatrooms for the authenticated user with metadata including unread message counts, last message previews, and participant info. Results are sorted by most recent activity (newest first).

**Headers:**
```
Authorization: Bearer <your_jwt_token>
Accept-Language: en  (or tr, de, pl)
```

**Success Response (200):**
```json
[
  {
    "previewProfile": {
      "providerId": "000708.abc123.1234",
      "name": "John Doe",
      "username": "johndoe_traveler",
      "avatarUrl": "https://example.com/avatar.jpg"
    },
    "unreadMessageCount": 3,
    "lastMessage": "See you there!",
    "lastMessageTime": "2025-12-11T14:30:00.000000+00:00"
  },
  {
    "previewProfile": {
      "providerId": "000708.def456.5678",
      "name": "Jane Smith",
      "username": "janesmith_explorer",
      "avatarUrl": "https://example.com/avatar2.jpg"
    },
    "unreadMessageCount": 0,
    "lastMessage": "Thanks!",
    "lastMessageTime": "2025-12-10T18:20:00.000000+00:00"
  }
]
```

**Empty Inbox:**
```json
[]
```

**Chatroom with No Messages:**
```json
[
  {
    "previewProfile": {
      "providerId": "000708.xyz789.9999",
      "name": "New Contact",
      "username": "newuser_2025",
      "avatarUrl": null
    },
    "unreadMessageCount": 0,
    "lastMessage": null,
    "lastMessageTime": "2025-12-11T09:15:00.000000+00:00"
  }
]
```

**Field Descriptions:**
- `previewProfile`: Preview information about the other participant
- `unreadMessageCount`: Number of unread messages (0 if all read)
- `lastMessage`: Content of the last message (null if no messages yet)
- `lastMessageTime`: Timestamp of last message or chatroom creation

**Notes:**
- Results sorted by `lastMessageTime` descending (most recent first)
- Empty chatrooms are included with `lastMessage: null`
- `lastMessageTime` uses chatroom creation time if no messages exist

---

### 4. Mark Chatroom as Read

**Endpoint:** `POST /api/chatrooms/{chatroomId}/mark-read`

**Description:** Marks all messages in a chatroom as read by updating the user's last read timestamp. 

**⚠️ Performance Optimization:** This endpoint does NOT validate chatroom existence or user access. Frontend must send valid UUIDs only.

**Headers:**
```
Authorization: Bearer <your_jwt_token>
Accept-Language: en  (or tr, de, pl)
```

**Path Parameters:**
- `chatroomId` (UUID): The unique identifier of the chatroom

**Success Response (200):**
```json
{
  "id": 123,
  "chatroomId": "550e8400-e29b-41d4-a716-446655440000",
  "userId": "000708.abc123.1234",
  "lastReadAt": "2025-12-11T15:45:30.123456Z"
}
```

**Error Responses:**

| Error Code | HTTP | Description | Action |
|------------|------|-------------|--------|
| `INTERNAL_ERROR` | 500 | Invalid UUID or database error | Ensure valid UUID sent |

**Usage Pattern:**
```swift
// When user opens a chatroom
func userOpenedChatroom(chatroomId: UUID) {
    // 1. Fetch messages (automatically marks as read)
    fetchChatHistory(chatroomId: chatroomId)
    
    // 2. Subscribe to real-time updates
    subscribeToMessages(chatroomId: chatroomId)
}

// Alternative: Manually mark as read without fetching messages
func markChatroomReadWithoutFetching(chatroomId: UUID) {
    // Only call this if you want to mark read WITHOUT fetching messages
    // (e.g., user briefly opens notification but doesn't view chat)
    markChatroomAsRead(chatroomId: chatroomId)
}
```

---

## 📬 STOMP Destinations

### Subscribe Destinations (Server → Client)

Client subscribes to these destinations to receive real-time updates.

| Destination | Description | Payload Received | When Triggered |
|-------------|-------------|------------------|----------------|
| `/topic/chatroom.{chatroomId}` | Chat messages in a specific room | `ResponseChatMessageDto` | When any participant sends a message |
| `/topic/chatroom.{chatroomId}/presence` | Online/offline status of chat partner | `PresenceUpdateDto` | When partner connects/disconnects |

**Example Subscription (iOS Swift):**
```swift
// Subscribe to chatroom messages
stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)")

// Subscribe to partner's presence updates
stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)/presence")
```

---

### Send Destinations (Client → Server)

Client sends messages to these destinations.

| Destination | Description | Payload to Send | Frequency | Required Auth |
|-------------|-------------|-----------------|-----------|---------------|
| `/app/chat.sendMessage` | Send a chat message | `RequestChatMessageDto` | On user action | ROLE_USER |
| `/app/presence.ping` | Heartbeat to stay online | `HeartbeatDto` | Every 10-15 seconds | Authenticated |

**Example Send (iOS Swift):**
```swift
// Send chat message
let message = RequestChatMessageDto(chatroomId: chatroomId, content: "Hello!")
stompClient.send(destination: "/app/chat.sendMessage", body: message.toJSON())

// Send presence heartbeat
let heartbeat = HeartbeatDto(type: "ping")
stompClient.send(destination: "/app/presence.ping", body: heartbeat.toJSON())
```

---

## 📦 Payload DTOs

### HeartbeatDto (Client → Server for presence)

**Two types of heartbeats:**

#### 1. Regular Heartbeat (Every 10-15 seconds)
```json
{
  "type": "ping"
}
```
- Sent every 10-15 seconds while app is active
- Keeps user marked as ONLINE
- Minimal battery drain
- Location fields are optional (omit for regular pings)

#### 2. Location Update Heartbeat (On app open)
```json
{
  "type": "ping",
  "latitude": 52.5200,
  "longitude": 13.4050
}
```
- Sent once when user opens the app
- Updates user's location on the map
- Includes GPS coordinates
- Also keeps user ONLINE

**Field Validation:**
- `type`: Always "ping" (required)
- `latitude`: Optional, must be between -90 and 90
- `longitude`: Optional, must be between -180 and 180

**Frequency:** 
- Regular ping: Every 10-15 seconds
- Location update: On app open + significant location change (>100m)

**Purpose:** 
- Keeps user marked as ONLINE in cache
- If heartbeats stop for 30+ seconds, user automatically becomes OFFLINE
- Optionally updates user's location for map feature

---

### RequestChatMessageDto (Client sends)
```json
{
  "chatroomId": "550e8400-e29b-41d4-a716-446655440000",
  "content": "Hello!"
}
```

**Validation Rules:**
- `chatroomId`: Required, valid UUID
- `content`: Required, max 2000 characters

### ResponseChatMessageDto (Client receives)
```json
{
  "id": 123,
  "senderId": "000708.abc123.1234",
  "content": "Hello!",
  "createdAt": "2025-12-06T10:30:00.000000+00:00"
}
```

**Field Details:**
- `id`: Message ID (auto-generated)
- `senderId`: Provider ID of the message sender
- `content`: Message text content (max 2000 characters)
- `createdAt`: ISO-8601 timestamp in UTC (e.g., `2025-12-17T14:30:45.123Z`)
  - Always stored in UTC on server
  - Client should convert to local timezone for display
  - Format: `YYYY-MM-DDTHH:mm:ss.SSSZ`

### PresenceUpdateDto (Client receives)
```json
{
  "providerId": "000708.abc123.1234",
  "status": "ONLINE"
}
```

**Status Values:** `ONLINE`, `OFFLINE`

---

## ⚠️ WebSocket Error Codes

When sending messages via WebSocket, these errors may be thrown by the server.

### Chat Message Errors (`/app/chat.sendMessage`)

| Error Code | HTTP | Description | Automated Action |
|------------|------|-------------|------------------|
| `CHATROOM_NOT_FOUND` | 404 | Chatroom doesn't exist | Remove from local cache, navigate back |
| `CHATROOM_NOT_PARTICIPANT` | 403 | You're not in this chatroom | Remove from local list, navigate back |
| `CHAT_ACCESS_DENIED` | 403 | Missing ROLE_USER permission | Re-authenticate, show login screen |
| `CHAT_MESSAGE_EMPTY` | 400 | Empty message content | Validate before sending (shouldn't happen) |
| `CHAT_MESSAGE_TOO_LONG` | 400 | Content exceeds 2000 chars | Show character counter, block send |
| `CHAT_SEND_FAILED` | 500 | Server failed to save message | Mark as failed, show retry button |
| `USER_NOT_FOUND` | 404 | Sender user not found | Re-authenticate (data corruption) |
| `VALIDATION_FAILED` | 400 | Invalid chatroomId or content | Check request format |

### Presence/Heartbeat Errors (`/app/presence.ping`)

| Error Code | HTTP | Description | Automated Action |
|------------|------|-------------|------------------|
| `CHAT_WEBSOCKET_AUTH_FAILED` | 401 | No authenticated principal found | Disconnect, refresh token, reconnect |
| `VALIDATION_FAILED` | 400 | Invalid latitude/longitude | Fix coordinates before sending |
| `LOCATION_UPDATE_FAILED` | 500 | Failed to update location | Log error, continue heartbeat without location |

### General WebSocket Errors

| Error Code | HTTP | Description | Automated Action |
|------------|------|-------------|------------------|
| `AUTHENTICATION_EXCEPTION` | 401 | Token expired or invalid | Disconnect, refresh token, reconnect |
| `ACCESS_TOKEN_EXPIRED` | 401 | Token expired during connection | Refresh token, reconnect |

**Error Response Format:**
Errors thrown in WebSocket handlers will be caught by the global exception handler and logged. The WebSocket message will be dropped (not broadcast). The sender may receive an error frame depending on STOMP client configuration.

**Important:** Unlike REST APIs, WebSocket errors don't return structured JSON responses. Clients should implement timeout detection for sent messages (if no broadcast received within 5 seconds, assume failure).

---

## 💓 Presence/Heartbeat System

### How It Works

TripApp uses a **dual-layer heartbeat system** to maintain user online status:

1. **STOMP Protocol Heartbeats** (Built-in)
   - Server sends heartbeat frames every 10 seconds
   - Client must respond every 10 seconds
   - Connection dropped if no response for 30 seconds
   - Handled automatically by STOMP client library

2. **Application-Level Presence Heartbeats** (Manual)
   - Client sends `/app/presence.ping` every 10-15 seconds
   - Updates user's ONLINE status in server cache
   - Optionally includes location data
   - Requires manual implementation

### Why Two Layers?

- **STOMP heartbeat**: Keeps WebSocket connection alive (network level)
- **Presence ping**: Keeps user marked as ONLINE in app (application level)
- If only STOMP heartbeat: User appears ONLINE even when app is backgrounded/minimized
- If only presence ping: Connection might drop due to network timeout

### Presence Status Logic

**User becomes ONLINE when:**
- WebSocket connection established (`SessionConnectedEvent`)
- Presence status cached
- Broadcast sent to all chatrooms where user is participant

**User becomes OFFLINE when:**
- WebSocket connection closed (`SessionDisconnectEvent`)
- Presence status evicted from cache
- Broadcast sent to all chatrooms where user is participant

**Automatic Timeout:**
- Cache TTL: 60 seconds (expires after write)
- If no heartbeat received for 60 seconds → status evicted → user appears OFFLINE
- Next heartbeat restores ONLINE status

### Implementation Details

**Connection Events:**
```java
// On WebSocket connect
@EventListener
public void handleSessionConnected(SessionConnectedEvent event) {
    presenceService.setUserConnected(providerId);
    // → Broadcasts ONLINE to all chatrooms
}

// On WebSocket disconnect
@EventListener
public void handleSessionDisconnected(SessionDisconnectEvent event) {
    presenceService.setUserDisconnected(providerId);
    // → Broadcasts OFFLINE to all chatrooms
}
```

**Heartbeat Handler:**
```java
@MessageMapping("/presence.ping")
public void handlePresence(HeartbeatDto dto, Map<String, Object> sessionAttrs) {
    presenceService.markUserOnline(providerId);
    
    // If location included, update user's position
    if (dto.hasLocation()) {
        locationService.update(providerId, dto.longitude(), dto.latitude());
    }
}
```

### Presence Broadcasts

When user connects/disconnects, server broadcasts presence update to:

**Destination:** `/topic/chatroom.{chatroomId}/presence`

**Payload:**
```json
{
  "providerId": "000708.abc123.1234",
  "status": "ONLINE"
}
```

**Status values:** `ONLINE`, `OFFLINE`

**Who receives:**
- All participants of chatrooms where user is a member
- Each user only receives updates for their active chatrooms

### "Late Joiner" Problem - SOLVED ✅

**The Problem:**
Previously, if User A was already online when User B joined, User B would never receive User A's online status because the broadcast happened before B subscribed.

**The Solution (Event-Driven):**
The server now listens for **subscription events**. When you subscribe to a presence topic:
1. Server detects your subscription to `/topic/chatroom.{id}/presence`
2. Server checks if the *other* participant is currently ONLINE
3. If ONLINE, server immediately sends a `PresenceUpdateDto` to the topic
4. You receive the initial status immediately after subscribing

**How to Use:**
Just subscribe! No extra API calls needed.

```swift
// Subscribe to real-time updates
stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)/presence") { update in
    // You will receive an immediate update if partner is ONLINE
    // You will also receive future updates
    updateOnlineStatus(userId: update.providerId, 
                      isOnline: update.status == "ONLINE")
}
```

**Result:** Phone B sees Phone A as online immediately upon entering the chat! ✅

### iOS Implementation

**Setup on app launch:**
```swift
class WebSocketManager {
    private var heartbeatTimer: Timer?
    
    func connect() {
        stompClient.connect { success in
            if success {
                self.startPresenceHeartbeat()
            }
        }
    }
    
    func startPresenceHeartbeat() {
        // Send heartbeat every 10 seconds
        heartbeatTimer = Timer.scheduledTimer(withTimeInterval: 10.0, repeats: true) { _ in
            let heartbeat = HeartbeatDto(type: "ping")
            self.stompClient.send(
                destination: "/app/presence.ping",
                body: heartbeat.toJSON()
            )
        }
        
        // Keep timer running in background
        RunLoop.current.add(heartbeatTimer!, forMode: .common)
    }
    
    func stopPresenceHeartbeat() {
        heartbeatTimer?.invalidate()
        heartbeatTimer = nil
    }
    
    func disconnect() {
        stopPresenceHeartbeat()
        stompClient.disconnect()
    }
}

// On app lifecycle events
func applicationDidEnterBackground() {
    // Keep heartbeat running to maintain ONLINE status
    // iOS allows limited background execution
}

func applicationWillTerminate() {
    webSocketManager.disconnect()
}
```

**With Location (On app open):**
```swift
func updateLocationAndHeartbeat() {
    locationManager.requestLocation { location in
        let heartbeat = HeartbeatDto(
            type: "ping",
            latitude: location.coordinate.latitude,
            longitude: location.coordinate.longitude
        )
        
        self.stompClient.send(
            destination: "/app/presence.ping",
            body: heartbeat.toJSON()
        )
    }
}

// Call once on app open or significant location change
func applicationDidBecomeActive() {
    updateLocationAndHeartbeat()
}
```

**Subscribe to Presence Updates:**
```swift
// Subscribe when opening a chat
func openChat(chatroomId: UUID) {
    // Subscribe to messages
    stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)")
    
    // Subscribe to partner's presence
    stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)/presence") { message in
        let presence = try? JSONDecoder().decode(PresenceUpdateDto.self, from: message.body)
        
        if presence?.providerId == self.chatPartnerId {
            self.updatePartnerStatus(presence?.status == "ONLINE")
        }
    }
}
```

---

## Flow Examples

### Opening a 1-on-1 Chat

```
┌─────────┐                                    ┌─────────┐
│  iOS    │                                    │ Server  │
└────┬────┘                                    └────┬────┘
     │                                              │
     │  1. POST /api/chatrooms                      │
     │  {userAId, userBId}                          │
     │─────────────────────────────────────────────►│
     │                                              │
     │  {id: "chatroom-uuid"}                       │
     │◄─────────────────────────────────────────────│
     │                                              │
     │  2. GET /api/chatrooms/{id}/messages         │
     │─────────────────────────────────────────────►│
     │                                              │
     │  [array of messages]                         │
     │◄─────────────────────────────────────────────│
     │                                              │
     │  3. SUBSCRIBE /topic/chatroom.{id}           │
     │─────────────────────────────────────────────►│
     │                                              │
     │  4. SUBSCRIBE /topic/chatroom.{id}/presence  │
     │─────────────────────────────────────────────►│
     │                                              │
```

### Sending a Message

```
┌─────────┐                                    ┌─────────┐
│  iOS    │                                    │ Server  │
└────┬────┘                                    └────┬────┘
     │                                              │
     │  SEND /app/chat.sendMessage                  │
     │  {chatroomId, content}                       │
     │─────────────────────────────────────────────►│
     │                                              │
     │         Server validates & saves             │
     │                                              │
     │  MESSAGE /topic/chatroom.{id}                │
     │  {id, senderId, content, createdAt}          │
     │◄─────────────────────────────────────────────│
     │                                              │
     │  (Both participants receive this)            │
     │                                              │
```

### Presence Updates

```
┌─────────┐         ┌─────────┐         ┌─────────┐
│ User A  │         │ Server  │         │ User B  │
└────┬────┘         └────┬────┘         └────┬────┘
     │                   │                   │
     │  WebSocket        │                   │
     │  CONNECT          │                   │
     │──────────────────►│                   │
     │                   │                   │
     │                   │  MESSAGE          │
     │                   │  /topic/chatroom  │
     │                   │  .{id}/presence   │
     │                   │  {A, ONLINE}      │
     │                   │──────────────────►│
     │                   │                   │
     │  WebSocket        │                   │
     │  DISCONNECT       │                   │
     │──────────────────►│                   │
     │                   │                   │
     │                   │  MESSAGE          │
     │                   │  {A, OFFLINE}     │
     │                   │──────────────────►│
     │                   │                   │
```

---

## iOS Implementation Guide

### Connection Setup (On App Launch)

```swift
// 1. Get access token
let accessToken = TokenManager.shared.getAccessToken()

// 2. Connect to single WebSocket (handles ALL features)
let url = URL(string: "wss://api.tripapp.com/ws?token=\(accessToken)")!
stompClient.connect(url: url)

// 3. Start presence heartbeat (runs in background)
stompClient.onConnect {
    self.startPresenceHeartbeat()
}

// 4. If opening chat, subscribe to specific chatroom
func openChat(chatroomId: UUID) {
    stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)")
    stompClient.subscribe(destination: "/topic/chatroom.\(chatroomId)/presence")
}
```

### Presence Heartbeat (Keep User Online)

```swift
private var heartbeatTimer: Timer?

func startPresenceHeartbeat() {
    // Send heartbeat every 10 seconds
    heartbeatTimer = Timer.scheduledTimer(withTimeInterval: 10.0, repeats: true) { _ in
        let heartbeat = ["type": "ping"]
        self.stompClient.send(
            destination: "/app/presence.ping",
            body: heartbeat.toJSON()
        )
    }
    
    // Important: Keep timer running in background
    RunLoop.current.add(heartbeatTimer!, forMode: .common)
}

func stopPresenceHeartbeat() {
    heartbeatTimer?.invalidate()
    heartbeatTimer = nil
}

// Call on app termination
func applicationWillTerminate() {
    stopPresenceHeartbeat()
    stompClient.disconnect()
}
```

### Sending Chat Messages

```swift
let message = RequestChatMessageDto(
    chatroomId: chatroomId,
    content: messageText
)

stompClient.send(
    destination: "/app/chat.sendMessage",
    body: message.toJSON()
)
```

### Reconnection Strategy

```swift
// On disconnect
func onDisconnect() {
    var delay = 1.0
    let maxDelay = 30.0
    var attempts = 0
    let maxAttempts = 10
    
    func attemptReconnect() {
        guard attempts < maxAttempts else {
            handleConnectionFailed()
            return
        }
        
        DispatchQueue.main.asyncAfter(deadline: .now() + delay) {
            // If token expired, refresh first
            if TokenManager.shared.isTokenExpired() {
                TokenManager.shared.refreshToken { success in
                    if success {
                        self.connect()
                    } else {
                        // Redirect to login
                        self.handleSessionExpired()
                    }
                }
            } else {
                self.connect()
            }
            
            attempts += 1
            delay = min(delay * 2, maxDelay) // Exponential backoff
            
            if !self.isConnected {
                attemptReconnect()
            }
        }
    }
    
    attemptReconnect()
}
```

---

## ⚙️ Server WebSocket Configuration

For frontend developer reference - these are configured on the backend:

### Connection Settings

```java
@Configuration
public class WebsocketConfig {
    // STOMP endpoints
    registry.addEndpoint("/api/ws")
        .setAllowedOrigins("*")  // Configure for production
        .addInterceptors(jwtHandshakeInterceptor);
    
    // Message broker
    registry.enableSimpleBroker("/topic", "/queue", "/user")
        .setTaskScheduler(heartBeatScheduler())
        .setHeartbeatValue(new long[]{10000, 10000}); // 10s send, 10s receive
    
    // Application destination prefix
    registry.setApplicationDestinationPrefixes("/app");
    
    // User destination prefix
    registry.setUserDestinationPrefix("/user");
    
    // Cache limit (8KB)
    registry.setCacheLimit(8192);
}
```

### Authentication Flow

```java
// 1. Handshake Interceptor (validates JWT during connection)
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {
    public boolean beforeHandshake(ServerHttpRequest request, ...) {
        String token = extractToken(request); // From header or query param
        Jwt jwt = jwtDecoder.decode(token);   // Validates and decodes
        
        // Store principal in session
        attributes.put("principal", new UsernamePasswordAuthenticationToken(...));
        return true; // Allow connection
    }
}

// 2. Channel Interceptor (sets auth for each message)
@Component
public class AuthChannelInterceptor implements ChannelInterceptor {
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        // Extract principal from session
        Authentication auth = sessionAttributes.get("principal");
        accessor.setUser(auth);  // Set user for @MessageMapping handlers
        return message;
    }
}

// 3. Event Listener (handles connect/disconnect)
@Component
public class ChatWsEventListener {
    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        String providerId = event.getUser().getName();
        presenceService.setUserConnected(providerId);
        // → Broadcasts ONLINE to chatrooms
    }
    
    @EventListener
    public void handleSessionDisconnected(SessionDisconnectEvent event) {
        String providerId = event.getUser().getName();
        presenceService.setUserDisconnected(providerId);
        // → Broadcasts OFFLINE to chatrooms
    }
}
```

---

## 🔒 Security Notes

### 1. Chatroom Access Control

Users can only:
- Access messages from chatrooms they participate in
- Send messages to chatrooms they participate in
- Receive messages from chatrooms they're subscribed to

**Authorization is checked:**
- During REST API calls (Spring Security)
- In WebSocket message handlers (manual check against principal)

### 2. Authentication

**Initial Connection:**
- JWT token validated during WebSocket handshake
- Invalid/missing token → connection rejected (HTTP 401)
- Valid token → principal stored in session

**During Active Connection:**
- Token expiry doesn't disconnect immediately
- Each message handler checks authorization manually
- If token expires, new messages will fail authorization

**Recommendation:** Proactively refresh token before expiry (e.g., when 80% of TTL elapsed)

### 3. Content Filtering

- All message content is validated (max 2000 chars)
- Content filtering/moderation can be added in `ChatService.sendMessage()`
- Broadcast only occurs after successful save to database

### 4. Rate Limiting (Future)

Consider implementing:
- Message rate limit per user (e.g., max 10 messages/minute)
- Heartbeat rate validation (block spam)
- Connection attempt rate limiting

---

## 🐛 Troubleshooting

### Connection Issues

**Problem:** Connection rejected with 401
- **Cause:** Missing or invalid JWT token
- **Fix:** Ensure token is passed in header or query param
- **Fix:** Check token hasn't expired

**Problem:** Connection drops after ~30 seconds
- **Cause:** STOMP heartbeat not being sent by client
- **Fix:** Ensure STOMP client library has heartbeat enabled
- **Fix:** Check `setHeartbeat([10000, 10000])` in client config

**Problem:** User shows OFFLINE despite being connected
- **Cause:** No `/app/presence.ping` heartbeats being sent
- **Fix:** Implement presence heartbeat timer (every 10-15s)
- **Fix:** Check timer isn't paused when app backgrounds
- **Note:** Presence cache expires after 60 seconds without heartbeat

### Message Issues

**Problem:** Sent message doesn't appear in chat
- **Cause:** Validation failed or user not participant
- **Check:** Server logs for error messages
- **Check:** `CHATROOM_NOT_PARTICIPANT` or `VALIDATION_FAILED` errors

**Problem:** Messages delayed or out of order
- **Cause:** Network latency or server overload
- **Fix:** Implement optimistic UI updates (show sent message immediately)
- **Fix:** Add timestamp-based ordering on client

**Problem:** Duplicate messages received
- **Cause:** Multiple subscriptions to same destination
- **Fix:** Unsubscribe before re-subscribing when navigating
- **Fix:** Track subscription IDs and cleanup properly

### Presence Issues

**Problem:** User stuck ONLINE after disconnect
- **Cause:** Heartbeat timer not stopped on disconnect
- **Fix:** Call `stopPresenceHeartbeat()` in disconnect handler
- **Fix:** Ensure timer is invalidated properly

**Problem:** User flickers between ONLINE/OFFLINE
- **Cause:** Network instability causing frequent reconnects
- **Fix:** Implement debouncing on presence updates (wait 5s before showing OFFLINE)
- **Fix:** Add reconnection strategy with exponential backoff

---

## 📚 Best Practices

### Client-Side

1. **Single WebSocket Connection**
   - Connect once on app launch
   - Reuse for all features (chat, presence, future features)
   - Don't create multiple connections

2. **Heartbeat Management**
   - Start presence heartbeat immediately after connection
   - Keep running in background (iOS allows limited background execution)
   - Stop on disconnect/app termination

3. **Subscription Management**
   - Subscribe to destinations when entering feature (e.g., opening chat)
   - Unsubscribe when leaving feature (e.g., closing chat)
   - Track subscription IDs for proper cleanup

4. **Error Handling**
   - Implement timeout detection for sent messages (5s)
   - Show retry UI for failed messages
   - Handle token expiry gracefully (refresh + reconnect)

5. **Optimistic UI Updates**
   - Show sent message immediately (don't wait for broadcast)
   - Add "sending" indicator
   - Update to "sent" when broadcast received
   - Mark as "failed" if timeout

6. **Reconnection Strategy**
   - Exponential backoff (1s → 2s → 4s → ... → 30s max)
   - Max retry attempts (10)
   - Refresh token before reconnecting if expired

### Testing

**Manual Testing Tools:**
- Browser: `src/main/resources/static/chat-test.html`
- Desktop: Postman (supports WebSocket)
- iOS Simulator: Your app

**Test Scenarios:**
1. ✅ Connect with valid token
2. ✅ Connect with expired token (should reject)
3. ✅ Send message in chatroom you're in
4. ✅ Send message in chatroom you're NOT in (should fail)
5. ✅ Heartbeat keeps user ONLINE
6. ✅ Stop heartbeat → user goes OFFLINE after 30s
7. ✅ Disconnect → user goes OFFLINE immediately
8. ✅ Reconnect → user goes ONLINE again
9. ✅ Token expires during connection (should handle gracefully)

---

## 🔮 Future Destinations (Planned)

| Destination | Description | Status |
|-------------|-------------|--------|
| `/topic/chatroom.{id}/typing` | Typing indicators | Planned |
| `/topic/chatroom.{id}/read` | Read receipts | Planned |
| `/user/queue/notifications` | Personal notifications | Planned |
| `/topic/friendlist/presence` | Friend presence updates | Planned |
| `/app/location.update` | Real-time location sharing | Planned |

---

## 📞 Support

If you encounter issues not covered in this documentation:
1. Check server logs for error messages
2. Review this troubleshooting section
3. Contact backend team with:
   - Error message/code
   - Steps to reproduce
   - Client-side logs
   - Server-side timestamp of the issue

---

**End of Document**

