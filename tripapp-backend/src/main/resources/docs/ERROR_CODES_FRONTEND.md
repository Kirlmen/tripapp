# TripApp Error Codes - Frontend Integration Guide

**Version:** 1.0  
**Last Updated:** November 29, 2025  
**Target Platform:** iOS Frontend

---

## 📋 Overview

This document provides a complete reference of error codes returned by the TripApp backend API. Use these error codes to implement automated error handling, user feedback, and navigation flows in the iOS application.

### Error Response Format

All error responses follow this JSON structure:

```json
{
  "apiPath": "uri=/api/endpoint",
  "httpStatus": 400,
  "errorCode": "ERROR_CODE_NAME",
  "errorMessage": "Human-readable error message (localized)",
  "errorTime": "2025-11-29T14:30:45.123456789",
  "fieldErrors": [
    {
      "field": "fieldName",
      "rejectedValue": "value",
      "message": "Field-specific error message"
    }
  ]
}
```

**Note:** `fieldErrors` array is only present for validation errors (HTTP 400).

---

## 🔄 Automated Actions Required

### Critical Actions (Must Implement)

| Error Code | HTTP | Action | Priority |
|------------|------|--------|----------|
| `ACCESS_TOKEN_EXPIRED` | 401 | Auto-redirect to login screen | **CRITICAL** |
| `REFRESH_TOKEN_EXPIRED` | 401 | Auto-redirect to login screen + clear local storage | **CRITICAL** |
| `REFRESH_TOKEN_REVOKED` | 403 | Force logout + redirect to login | **CRITICAL** |
| `REFRESH_TOKEN_REPLAY` | 409 | Force logout + show security alert | **CRITICAL** |
| `AUTHENTICATION_EXCEPTION` | 401 | Auto-redirect to login screen | **CRITICAL** |
| `INVALID_APP_VERSION` | 426 | Show "Update Required" modal (block app usage) | **CRITICAL** |

### Recommended Actions

| Error Code | HTTP | Action | Priority |
|------------|------|--------|----------|
| `USER_NOT_FOUND` | 404 | Retry or show "User not found" message | HIGH |
| `PROFILE_BLOCKED_RELATIONSHIP` | 403 | Show "Cannot view profile" message + go back | HIGH |
| `CHATROOM_NOT_FOUND` | 404 | Remove from local cache + go back to chat list | HIGH |
| `CHATROOM_NOT_PARTICIPANT` | 403 | Remove from local list + go back | HIGH |
| `CHAT_WEBSOCKET_AUTH_FAILED` | 401 | Refresh token + reconnect WebSocket | HIGH |
| `MATCHING_NO_RESULTS` | 404 | Show empty state UI | MEDIUM |
| `VALIDATION_FAILED` | 400 | Highlight form fields from `fieldErrors` | HIGH |

---

## 📚 Error Codes by Category

## 1. Authentication & Security Errors

### 🔐 Critical Security Errors

#### `ACCESS_TOKEN_EXPIRED`
- **HTTP Status:** 401 Unauthorized
- **Message (EN):** "Session timeout. Please log in back."
- **Automated Action:** 
  - Clear access token from memory
  - Attempt token refresh using refresh token
  - If refresh fails → redirect to login screen
- **User Message:** "Your session has expired. Please log in again."

#### `REFRESH_TOKEN_EXPIRED`
- **HTTP Status:** 401 Unauthorized
- **Message (EN):** "Session timeout. Please log in back."
- **Automated Action:**
  - Clear ALL tokens (access + refresh)
  - Clear user data from local storage
  - Redirect to login screen
- **User Message:** "Your session has expired. Please log in again."

#### `REFRESH_TOKEN_REVOKED`
- **HTTP Status:** 403 Forbidden
- **Message (EN):** "Refresh token is revoked."
- **Automated Action:**
  - Force logout
  - Clear all authentication data
  - Redirect to login screen
- **User Message:** "Your session has been terminated. Please log in again."

#### `REFRESH_TOKEN_REPLAY`
- **HTTP Status:** 409 Conflict
- **Message (EN):** "Token replay error."
- **Automated Action:**
  - Force logout immediately
  - Clear all data
  - Show security alert modal
  - Redirect to login screen
- **User Message:** "⚠️ Security Alert: Suspicious activity detected. Please log in again."

#### `AUTHENTICATION_EXCEPTION`
- **HTTP Status:** 401 Unauthorized
- **Message (EN):** "Authentication failed."
- **Automated Action:**
  - Redirect to login screen
- **User Message:** "Authentication failed. Please log in again."

#### `ACCESS_TOKEN_REQUIRED`
- **HTTP Status:** 401 Unauthorized
- **Message (EN):** "Access token is required."
- **Automated Action:**
  - Redirect to login screen
- **User Message:** "Please log in to continue."

#### `ACCESS_TOKEN_INVALID`
- **HTTP Status:** 401 Unauthorized
- **Message (EN):** "Access token payload's sub or role is incorrect."
- **Automated Action:**
  - Clear access token
  - Attempt token refresh
  - If refresh fails → redirect to login
- **User Message:** "Session invalid. Please log in again."

#### `INVALID_APP_VERSION`
- **HTTP Status:** 426 Upgrade Required
- **Message (EN):** "Invalid app version. Please update your app."
- **Message (TR):** "Eski versiyon. Lütfen uygulamayı güncelleyin."
- **Automated Action:**
  - Show blocking modal: "Update Required"
  - Button: "Update Now" → Open App Store
  - Prevent app usage until updated
- **User Message:** "A new version is required. Please update the app."

---

### 🔑 Token Generation Errors

#### `ACCESS_TOKEN_GENERATION_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to generate access token."
- **Action:** Show error + retry button

#### `REFRESH_TOKEN_GENERATION_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Refresh token generation failed."
- **Action:** Show error + retry button or redirect to login

#### `TOKEN_SECRET_NOT_CONFIGURED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Token secret is not configured. Please contact system administrator."
- **Action:** Show "Service temporarily unavailable" message

#### `TOKEN_APPLE_SECRET_NOT_CONFIGURED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Apple JWT secret is not configured."
- **Action:** Show "Apple Sign-In temporarily unavailable"

---

### 🔒 OAuth Provider Errors

#### `IDTOKEN_VALIDATION_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Provider's IdToken validation failed."
- **Action:** Show "Login failed. Please try again."

#### `AUTH_PROVIDER_ERROR`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Authentication Provider error."
- **Action:** Show "Login failed. Please try again."

#### `IDTOKEN_DECODING_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Provider's id token decoding failed."
- **Action:** Show "Login failed. Please try again."

---

## 2. User & Registration Errors

#### `USER_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "User not found. id: {providerId}"
- **Automated Action:**
  - If on profile page → show "User not found" + go back
  - If own profile → logout and redirect to login (data corruption)
- **User Message:** "User not found."

#### `EMAIL_ALREADY_EXISTS`
- **HTTP Status:** 409 Conflict
- **Message (EN):** "User already registered with the same email."
- **Action:** Show "Email already registered. Please use a different email or log in."

#### `ONBOARDING_FAILED`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Couldn't update the user data for onboarding."
- **Action:** Show error + retry button

#### `USER_REGISTER_FAILED`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "User register failed."
- **Action:** Show error + retry button

---

## 3. Profile & User Data Errors

#### `PROFILE_BLOCKED_RELATIONSHIP`
- **HTTP Status:** 403 Forbidden
- **Message (EN):** "Cannot view profile - blocked relationship exists."
- **Automated Action:**
  - Show alert: "Cannot view this profile"
  - Navigate back to previous screen
- **User Message:** "This profile is not accessible."

#### `PROFILE_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update profile data. Please try again."
- **Action:** Show error toast + retry button

#### `VISITED_COUNTRIES_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update visited countries. Please try again."
- **Action:** Show error toast + retry button

#### `USER_LANGUAGE_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update known languages. Please try again."
- **Action:** Show error toast + retry button

#### `USER_LANGUAGE_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete known languages. Please try again."
- **Action:** Show error toast + retry button

#### `USER_STYLE_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update user styles. Please try again."
- **Action:** Show error toast + retry button

#### `USER_STYLE_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete user styles. Please try again."
- **Action:** Show error toast + retry button

#### `USER_INTEREST_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update user interests. Please try again."
- **Action:** Show error toast + retry button

#### `USER_INTEREST_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete user interests. Please try again."
- **Action:** Show error toast + retry button

#### `USER_SOCIALS_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update social media links. Please try again."
- **Action:** Show error toast + retry button

#### `USER_SOCIALS_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete social media links. Please try again."
- **Action:** Show error toast + retry button

---

## 4. Avatar & Storage Errors

#### `AVATAR_UPLOAD_FAILED`
- **HTTP Status:** 502 Bad Gateway
- **Message (EN):** "Failed to upload avatar. Please try again."
- **Action:** Show error toast + retry button

#### `AVATAR_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete avatar. Please try again."
- **Action:** Show error toast + retry button

#### `AVATAR_VERIFICATION_FAILED`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Avatar verification failed. The file may not exist in storage."
- **Action:** Show error + ask user to re-upload

#### `AVATAR_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "Avatar not found in storage."
- **Action:** Show default avatar

#### `USER_AVATAR_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete user avatar. Please try again."
- **Action:** Show error toast + retry button

#### `STORAGE_FILE_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "File not found in storage."
- **Action:** Show "File not found" error

#### `STORAGE_INVALID_URL`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Invalid storage URL format."
- **Action:** Show "Invalid file URL" error

#### `STORAGE_INVALID_EXTENSION`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Invalid file extension. Only jpg, jpeg, png, and webp are allowed."
- **Automated Action:**
  - Block file selection for invalid types
  - Show file type picker filtered to jpg, jpeg, png, webp only
- **User Message:** "Please select a JPG, PNG, or WEBP image."

#### `STORAGE_UPLOAD_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to upload file to storage. Please try again."
- **Action:** Show error toast + retry button

#### `STORAGE_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete file from storage. Please try again."
- **Action:** Show error toast + retry button

#### `STORAGE_VERIFICATION_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to verify file in storage. Please try again."
- **Action:** Show error toast + retry button

#### `STORAGE_OBJECT_KEY_INVALID`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Invalid storage object key format."
- **Action:** Show "Invalid file" error

---

## 5. Trips Errors

#### `TRIP_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "Trip not found with the given ID."
- **Automated Action:**
  - Remove trip from local cache
  - Refresh trip list
  - Navigate back to trip list
- **User Message:** "Trip not found."

#### `TRIP_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update trip. Please try again."
- **Action:** Show error toast + retry button

#### `TRIP_DELETE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to delete trip. Please try again."
- **Action:** Show error toast + retry button

#### `TRIP_SAVE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to save trip. Please try again."
- **Action:** Show error toast + retry button

#### `TRIP_STYLE_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "Trip style not found with the given ID."
- **Action:** Show error + reload trip styles list

#### `TRIP_STYLE_ASSIGNMENT_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to assign trip styles. Please try again."
- **Action:** Show error toast + retry button

#### `TRIP_CRUD_EXCEPTION`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "CRUD Operation failed: {details}"
- **Action:** Show error toast + retry button

---

## 6. Friendship & Social Errors

#### `FRIENDSHIP_SELF_REQUEST`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Cannot send friend request to yourself."
- **Action:** Show alert: "You cannot send a friend request to yourself"

#### `FRIENDSHIP_ALREADY_EXISTS`
- **HTTP Status:** 409 Conflict
- **Message (EN):** "You are already friends with this user."
- **Automated Action:**
  - Update local friendship status to "ACCEPTED"
  - Update UI to show "Friends" button state
- **User Message:** "You are already friends."

#### `FRIENDSHIP_ALREADY_PENDING`
- **HTTP Status:** 409 Conflict
- **Message (EN):** "Friend request already pending."
- **Automated Action:**
  - Update local status to "PENDING"
  - Update UI to show "Pending" button state
- **User Message:** "Friend request already sent."

#### `FRIENDSHIP_BLOCKED_BY_USER`
- **HTTP Status:** 403 Forbidden
- **Message (EN):** "Cannot send request - user has blocked you."
- **Automated Action:**
  - Disable send request button
  - Show "Unable to send request" message
- **User Message:** "Unable to send friend request."

#### `FRIENDSHIP_NO_PENDING_REQUEST`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "No pending friend request found from this user."
- **Action:** Refresh friendship status from server

#### `FRIENDSHIP_CANNOT_ACCEPT`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Cannot accept this friend request."
- **Action:** Show error + refresh status

#### `FRIENDSHIP_CANNOT_REJECT`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Cannot reject this friend request."
- **Action:** Show error + refresh status

#### `FRIENDSHIP_CANNOT_CANCEL`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Cannot cancel this friend request."
- **Action:** Show error + refresh status

#### `FRIENDSHIP_NOT_FRIENDS`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "You are not friends with this user."
- **Automated Action:**
  - Update local status
  - Update UI to show "Add Friend" button
- **User Message:** "You are not friends with this user."

#### `FRIENDSHIP_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "Friendship relationship not found."
- **Action:** Update UI to initial state (no friendship)

#### `FRIENDSHIP_NOT_BLOCKED`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "This user is not blocked."
- **Action:** Update UI to show correct blocked status

---

## 7. Chat & Messaging Errors

### 🗨️ Chatroom Errors

#### `CHATROOM_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "Chatroom not found."
- **Automated Action:**
  - Remove chatroom from local cache
  - Navigate back to chat list
  - Refresh chatroom list
- **User Message:** "This conversation no longer exists."

#### `CHATROOM_NOT_PARTICIPANT`
- **HTTP Status:** 403 Forbidden
- **Message (EN):** "You are not a participant of this chatroom."
- **Automated Action:**
  - Remove chatroom from local list
  - Navigate back to chat list
- **User Message:** "You don't have access to this conversation."

#### `CHATROOM_CREATION_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to create chatroom. Please try again."
- **Action:** Show error toast + retry button

#### `CHAT_SELF_CHATROOM`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Cannot create a chatroom with yourself."
- **Action:** Show error toast (should be prevented in UI)

### 💬 Message Errors

#### `CHAT_MESSAGE_EMPTY`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Message content cannot be empty."
- **Automated Action:**
  - Prevent sending (should be validated locally)
  - Highlight input field if somehow sent
- **User Message:** "Please enter a message."

#### `CHAT_MESSAGE_TOO_LONG`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Message exceeds maximum length of 2000 characters."
- **Automated Action:**
  - Show character count warning
  - Prevent sending until under limit
- **User Message:** "Message is too long. Maximum 2000 characters."

#### `CHAT_SEND_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to send message. Please try again."
- **Automated Action:**
  - Mark message as failed in UI
  - Show retry button on message bubble
- **User Message:** "Message failed to send. Tap to retry."

### 🔌 WebSocket Errors

#### `CHAT_WEBSOCKET_AUTH_FAILED`
- **HTTP Status:** 401 Unauthorized
- **Message (EN):** "WebSocket authentication failed. Please reconnect."
- **Automated Action:**
  - Attempt to refresh access token
  - Reconnect WebSocket with new token
  - If refresh fails → redirect to login
- **User Message:** "Connection lost. Reconnecting..."

#### `CHAT_ACCESS_DENIED`
- **HTTP Status:** 403 Forbidden
- **Message (EN):** "You do not have permission to perform this action."
- **Automated Action:**
  - Check user roles
  - If role missing → redirect to login (possible token issue)
- **User Message:** "Unable to send message. Please try again."

### WebSocket Connection Handling

**Connection Flow:**
1. Get access token
2. Connect to `wss://api.tripapp.com/ws?token={accessToken}`
3. On disconnect → attempt reconnect with exponential backoff
4. On auth failure → refresh token → reconnect

**REST Endpoints:**
- `POST /api/chatrooms` - Create or get chatroom (returns chatroom ID)
- `GET /api/chatrooms/{chatroomId}/messages` - Get chat history (requires participant access)

**Subscription Topics:**
- `/topic/chatroom.{chatroomId}` - Receive messages for a chatroom
- `/topic/chatroom.{chatroomId}/presence` - Receive user online/offline status

**Send Message Destination:**
- `/app/chat.sendMessage` - Send a message (requires JSON payload)

**Reconnection Strategy:**
```
Attempt 1: immediate
Attempt 2: after 1s
Attempt 3: after 2s
Attempt 4: after 4s
Attempt 5: after 8s
...max 30s between attempts
After 5 consecutive failures: show "Connection failed" error
```

---

## 8. Matching Errors

#### `MATCHING_NO_RESULTS`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "No matching users found for your criteria."
- **Automated Action:**
  - Show empty state UI with illustration
  - Suggest: "Try adjusting your travel dates or destination"
- **User Message:** "No travelers found for this destination."

#### `MATCHING_INVALID_CRITERIA`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Invalid matching criteria provided."
- **Action:** Show validation error + highlight invalid fields

---

## 9. Validation Errors

#### `VALIDATION_FAILED`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Validation failed."
- **Automated Action:**
  - Parse `fieldErrors` array from response
  - Highlight each invalid field in the form
  - Show field-specific error messages below each field
  - Focus on first invalid field
- **Covers Multiple Validation Types:**
  - ✅ Request Body validation (`@Valid` on `@RequestBody`)
  - ✅ Path Variable validation (`@PathVariable` with `@Validated`)
  - ✅ Request Parameter validation (`@RequestParam` with constraints)
  - ✅ Method-level validation (`@Validated` on controller class)
- **Example Response (Request Body Validation):**
```json
{
  "apiPath": "uri=/api/auth/onboard",
  "httpStatus": 400,
  "errorCode": "VALIDATION_FAILED",
  "errorMessage": "Validation failed.",
  "errorTime": "2025-11-30T14:30:45.123456789",
  "fieldErrors": [
    {
      "field": "email",
      "rejectedValue": "invalid-email",
      "message": "Invalid email format"
    },
    {
      "field": "dateOfBirth",
      "rejectedValue": "2030-01-01",
      "message": "Date of birth must be in the past"
    }
  ]
}
```
- **Example Response (Path Variable Validation):**
```json
{
  "apiPath": "uri=/api/social/friends/invalidId123",
  "httpStatus": 400,
  "errorCode": "VALIDATION_FAILED",
  "errorMessage": "Validation failed.",
  "errorTime": "2025-11-30T14:30:45.123456789",
  "fieldErrors": [
    {
      "field": "id",
      "rejectedValue": "invalidId123",
      "message": "Invalid providerId format"
    }
  ]
}
```
- **Example Response (Type Mismatch):**
```json
{
  "apiPath": "uri=/api/trips/abc",
  "httpStatus": 400,
  "errorCode": "VALIDATION_FAILED",
  "errorMessage": "Validation failed.",
  "errorTime": "2025-11-30T14:30:45.123456789",
  "fieldErrors": [
    {
      "field": "id",
      "rejectedValue": "abc",
      "message": "Invalid value for parameter 'id'. Expected type: Integer"
    }
  ]
}
```

---

## 10. Database Errors

#### `DATABASE_ERROR`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "A database error occurred. Please try again later."
- **Action:** Show "Service temporarily unavailable" + retry button

#### `DATABASE_CONSTRAINT_VIOLATION`
- **HTTP Status:** 409 Conflict
- **Message (EN):** "Operation violates database constraints. The data may already exist or be referenced elsewhere."
- **Action:** Show "Data already exists or is in use" error

#### `DATABASE_CONNECTION_ERROR`
- **HTTP Status:** 503 Service Unavailable
- **Message (EN):** "Database service is temporarily unavailable. Please try again later."
- **Automated Action:**
  - Show "Service Unavailable" modal
  - Auto-retry after 5 seconds (max 3 retries)
  - If still fails → show "Please try again later"
- **User Message:** "Service temporarily unavailable. Please try again."

---

## 11. Generic Domain Errors

#### `RESOURCE_NOT_FOUND`
- **HTTP Status:** 404 Not Found
- **Message (EN):** "Resource not found."
- **Action:** Show "Not found" error + navigate back

#### `BAD_REQUEST`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Bad request. Reason: {reason}"
- **Action:** Show error message with reason

#### `INTERNAL_ERROR`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Internal server error."
- **Action:** Show "Something went wrong" + retry button

#### `ENTITY_DELETE_FAILED`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Delete failed. 1 or more items not found."
- **Action:** Show error + refresh list

---

## 🛠️ Implementation Guidelines

### 1. Error Handling Architecture

```swift
enum TripAppError {
    // Critical - Auto-redirect to login
    case sessionExpired
    case tokenExpired
    case tokenRevoked
    case authenticationFailed
    
    // Critical - Block app
    case appUpdateRequired
    
    // User action required
    case validationFailed(fields: [FieldError])
    case blockedRelationship
    case notFound
    
    // Retry possible
    case networkError
    case serverError
    case unknownError
}

struct ErrorResponse: Codable {
    let apiPath: String
    let httpStatus: Int
    let errorCode: String
    let errorMessage: String
    let errorTime: String
    let fieldErrors: [FieldError]?
}

struct FieldError: Codable {
    let field: String
    let rejectedValue: String?
    let message: String
}
```

### 2. Automated Error Handler

```swift
class ErrorHandler {
    static func handle(error: ErrorResponse, on viewController: UIViewController) {
        switch error.errorCode {
        // Critical - Session expired
        case "ACCESS_TOKEN_EXPIRED",
             "REFRESH_TOKEN_EXPIRED",
             "AUTHENTICATION_EXCEPTION":
            handleSessionExpired()
            
        // Critical - Security issue
        case "REFRESH_TOKEN_REVOKED",
             "REFRESH_TOKEN_REPLAY":
            handleSecurityAlert()
            
        // Critical - Force update
        case "INVALID_APP_VERSION":
            showUpdateRequiredModal()
            
        // Blocked relationship
        case "PROFILE_BLOCKED_RELATIONSHIP":
            showBlockedAlert(on: viewController)
            viewController.navigationController?.popViewController(animated: true)
            
        // Chat errors
        case "CHATROOM_NOT_FOUND",
             "CHATROOM_NOT_PARTICIPANT":
            // Remove from local cache and go back
            ChatManager.shared.removeChatroom(id: extractChatroomId(from: error.apiPath))
            viewController.navigationController?.popViewController(animated: true)
            showToast(message: error.errorMessage, on: viewController)
            
        case "CHAT_WEBSOCKET_AUTH_FAILED":
            // Attempt to reconnect with fresh token
            WebSocketManager.shared.reconnectWithTokenRefresh()
            
        case "CHAT_SEND_FAILED":
            // Mark message as failed, show retry option
            showMessageFailedToast(on: viewController)
            
        // No results
        case "MATCHING_NO_RESULTS":
            showEmptyState(on: viewController)
            
        // Validation errors
        case "VALIDATION_FAILED":
            if let fieldErrors = error.fieldErrors {
                highlightInvalidFields(fieldErrors, on: viewController)
            }
            
        // Generic errors with retry
        case "TRIP_UPDATE_FAILED",
             "TRIP_SAVE_FAILED",
             "PROFILE_UPDATE_FAILED":
            showRetryableError(message: error.errorMessage, on: viewController)
            
        default:
            showGenericError(message: error.errorMessage, on: viewController)
        }
    }
    
    private static func handleSessionExpired() {
        // Clear tokens
        TokenManager.shared.clearTokens()
        
        // Clear user data
        UserDefaults.standard.removeObject(forKey: "userData")
        
        // Navigate to login
        let loginVC = LoginViewController()
        let navController = UINavigationController(rootViewController: loginVC)
        navController.modalPresentationStyle = .fullScreen
        
        if let window = UIApplication.shared.windows.first {
            window.rootViewController = navController
            window.makeKeyAndVisible()
        }
    }
    
    private static func handleSecurityAlert() {
        // Show security alert
        let alert = UIAlertController(
            title: "⚠️ Security Alert",
            message: "Suspicious activity detected. Please log in again.",
            preferredStyle: .alert
        )
        alert.addAction(UIAlertAction(title: "OK", style: .default) { _ in
            handleSessionExpired()
        })
        
        if let topVC = UIApplication.getTopViewController() {
            topVC.present(alert, animated: true)
        }
    }
    
    private static func showUpdateRequiredModal() {
        let alert = UIAlertController(
            title: "Update Required",
            message: "A new version of TripApp is required. Please update to continue.",
            preferredStyle: .alert
        )
        alert.addAction(UIAlertAction(title: "Update Now", style: .default) { _ in
            if let url = URL(string: "https://apps.apple.com/app/tripapp/id123456789") {
                UIApplication.shared.open(url)
            }
        })
        
        if let topVC = UIApplication.getTopViewController() {
            topVC.present(alert, animated: true)
        }
    }
}
```

### 3. Network Layer Integration

```swift
class APIClient {
    func request<T: Codable>(
        endpoint: String,
        method: HTTPMethod,
        body: Encodable? = nil,
        completion: @escaping (Result<T, ErrorResponse>) -> Void
    ) {
        // ... network request code ...
        
        // On error response
        if let errorData = data, let errorResponse = try? JSONDecoder().decode(ErrorResponse.self, from: errorData) {
            
            // Auto-handle critical errors
            if shouldAutoHandle(errorCode: errorResponse.errorCode) {
                DispatchQueue.main.async {
                    ErrorHandler.handle(error: errorResponse, on: UIApplication.getTopViewController()!)
                }
            }
            
            completion(.failure(errorResponse))
            return
        }
    }
    
    private func shouldAutoHandle(errorCode: String) -> Bool {
        let autoHandleCodes = [
            "ACCESS_TOKEN_EXPIRED",
            "REFRESH_TOKEN_EXPIRED",
            "REFRESH_TOKEN_REVOKED",
            "REFRESH_TOKEN_REPLAY",
            "AUTHENTICATION_EXCEPTION",
            "INVALID_APP_VERSION"
        ]
        return autoHandleCodes.contains(errorCode)
    }
}
```

### 4. Token Refresh Logic

```swift
class TokenManager {
    func refreshAccessToken(completion: @escaping (Result<String, Error>) -> Void) {
        guard let refreshToken = getRefreshToken() else {
            completion(.failure(NSError(domain: "TokenManager", code: 401, userInfo: nil)))
            return
        }
        
        APIClient.shared.request(
            endpoint: "/api/auth/refresh",
            method: .POST,
            body: ["refreshToken": refreshToken]
        ) { (result: Result<TokenResponse, ErrorResponse>) in
            switch result {
            case .success(let response):
                self.saveAccessToken(response.accessToken)
                completion(.success(response.accessToken))
                
            case .failure(let error):
                // If refresh token expired, force logout
                if error.errorCode == "REFRESH_TOKEN_EXPIRED" {
                    ErrorHandler.handle(error: error, on: UIApplication.getTopViewController()!)
                }
                completion(.failure(error))
            }
        }
    }
}
```

---

## 🌍 Localization Support

The API supports localization via the `Accept-Language` header:

```swift
// Set language preference
let request = URLRequest(url: url)
request.setValue("en", forHTTPHeaderField: "Accept-Language")  // en, tr, de, pl

// Supported languages:
// - en: English
// - tr: Turkish (Türkçe)
// - de: German (Deutsch)
// - pl: Polish (Polski)
// - default: Fallback (English)
```

Error messages will be returned in the requested language.

---

## 12. Location Errors

These errors occur when managing user location data and performing proximity-based queries.

#### `LOCATION_UPDATE_FAILED`
- **HTTP Status:** 500 Internal Server Error
- **Message (EN):** "Failed to update location. Please try again."
- **Message (TR):** "Konum güncellenemedi. Lütfen tekrar deneyin."
- **Message (DE):** "Standort konnte nicht aktualisiert werden. Bitte versuchen Sie es erneut."
- **Message (PL):** "Nie udało się zaktualizować lokalizacji. Spróbuj ponownie."
- **Automated Action:**
  - Show error toast
  - Retry location update after 3 seconds
  - If retry fails → log error silently, don't block user
- **User Message:** "Failed to update your location."
- **Example Response:**
```json
{
  "apiPath": "uri=/api/location/upsert",
  "httpStatus": 500,
  "errorCode": "LOCATION_UPDATE_FAILED",
  "errorMessage": "Failed to update location. Please try again.",
  "errorTime": "2025-12-08T15:30:45.123456"
}
```

#### `LOCATION_INVALID_COORDINATES`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Invalid coordinates provided. Latitude must be between -90 and 90, longitude between -180 and 180."
- **Message (TR):** "Geçersiz koordinatlar sağlandı. Enlem -90 ile 90, boylam -180 ile 180 arasında olmalıdır."
- **Message (DE):** "Ungültige Koordinaten angegeben. Breitengrad muss zwischen -90 und 90, Längengrad zwischen -180 und 180 liegen."
- **Message (PL):** "Podano nieprawidłowe współrzędne. Szerokość geograficzna musi być między -90 a 90, długość geograficzna między -180 a 180."
- **Automated Action:**
  - Validate coordinates locally before sending to API
  - Show validation error if coordinates are out of range
  - Request location permission if coordinates are null
- **User Message:** "Invalid location coordinates."
- **Example Response:**
```json
{
  "apiPath": "uri=/api/location/upsert",
  "httpStatus": 400,
  "errorCode": "LOCATION_INVALID_COORDINATES",
  "errorMessage": "Invalid coordinates provided. Latitude must be between -90 and 90, longitude between -180 and 180.",
  "errorTime": "2025-12-08T15:30:45.123456"
}
```

#### `LOCATION_INVALID_RADIUS`
- **HTTP Status:** 400 Bad Request
- **Message (EN):** "Invalid radius provided. Radius must be a positive value."
- **Message (TR):** "Geçersiz yarıçap sağlandı. Yarıçap pozitif bir değer olmalıdır."
- **Message (DE):** "Ungültiger Radius angegeben. Radius muss ein positiver Wert sein."
- **Message (PL):** "Podano nieprawidłowy promień. Promień musi być wartością dodatnią."
- **Automated Action:**
  - Validate radius locally before API call (must be > 0)
  - Use default radius if invalid (e.g., 5000 meters)
- **User Message:** "Invalid search radius."
- **Example Response:**
```json
{
  "apiPath": "uri=/api/location/nearby",
  "httpStatus": 400,
  "errorCode": "LOCATION_INVALID_RADIUS",
  "errorMessage": "Invalid radius provided. Radius must be a positive value.",
  "errorTime": "2025-12-08T15:30:45.123456",
  "fieldErrors": [
    {
      "field": "radius",
      "rejectedValue": "-100",
      "message": "Radius must be a positive value"
    }
  ]
}
```

### Location API Integration Notes

**Endpoints:**
- `POST /api/location/upsert` - Update user location
- `POST /api/location/nearby` - Find nearby online users

**When to update location:**
1. **On app open** - Send location with heartbeat
2. **Significant location change** - iOS CLLocationManager delegate (e.g., moved >100m)
3. **Manual refresh** - User pulls down to refresh map

**Nearby users behavior:**
- Returns **empty array `[]`** if no online users nearby (NOT an error)
- Only returns users who are ONLINE (active WebSocket connection)
- Excludes the requesting user from results
- Results include user profile preview + location coordinates

**Example Swift Implementation:**
```swift
class LocationManager {
    func updateLocation(latitude: Double, longitude: Double) {
        // Validate locally first
        guard latitude >= -90 && latitude <= 90,
              longitude >= -180 && longitude <= 180 else {
            print("Invalid coordinates, not sending to server")
            return
        }
        
        let body = ["latitude": latitude, "longitude": longitude]
        apiClient.post("/api/location/upsert", body: body) { result in
            switch result {
            case .success:
                print("Location updated")
            case .failure(let error):
                if error.errorCode == "LOCATION_UPDATE_FAILED" {
                    // Retry after 3 seconds
                    DispatchQueue.main.asyncAfter(deadline: .now() + 3) {
                        self.updateLocation(latitude: latitude, longitude: longitude)
                    }
                }
            }
        }
    }
    
    func findNearbyUsers(latitude: Double, longitude: Double, radius: Double = 5000) {
        let body = [
            "latitude": latitude,
            "longitude": longitude,
            "radius": radius
        ]
        
        apiClient.post("/api/location/nearby", body: body) { result in
            switch result {
            case .success(let users):
                if users.isEmpty {
                    // Show empty state UI
                    self.showEmptyMapState()
                } else {
                    // Update map with nearby users
                    self.updateMap(with: users)
                }
            case .failure(let error):
                self.handleLocationError(error)
            }
        }
    }
}
```

---

## 🧪 Testing Error Scenarios

### Testing Authentication Errors

1. **Expired Token:**
   - Wait for token to expire (or manually expire in backend)
   - Make any API call
   - Verify auto-redirect to login

2. **Force Update:**
   - Send invalid `X-Tripapp-Version` header
   - Verify blocking modal appears

3. **Security Alert:**
   - Use same refresh token twice
   - Verify security alert modal

### Testing Validation Errors

```swift
// Test invalid email
let request = RegisterRequest(
    email: "invalid-email",  // Missing @
    name: "Test User"
)

// Expected response:
{
  "errorCode": "VALIDATION_FAILED",
  "fieldErrors": [
    {
      "field": "email",
      "rejectedValue": "invalid-email",
      "message": "Invalid email format"
    }
  ]
}
```

---

## 📱 UI/UX Recommendations

### 1. Error Toast (Non-Critical Errors)
- Show for 3-5 seconds
- Dismissible
- Use for: Update failed, Save failed, etc.

### 2. Modal Alert (Critical Errors)
- Blocking (must be dismissed)
- Clear action button
- Use for: Session expired, Update required, Security alert

### 3. Inline Validation (Form Errors)
- Red border on invalid fields
- Error message below field
- Use for: VALIDATION_FAILED

### 4. Empty State (No Results)
- Illustration + message
- Helpful suggestion
- Use for: MATCHING_NO_RESULTS

### 5. Retry Button
- Show for server errors
- Implement exponential backoff
- Use for: 500 errors, network errors

---

## 🔗 API Error Response Examples

### Example 1: Session Expired
```json
{
  "apiPath": "uri=/api/profile",
  "httpStatus": 401,
  "errorCode": "ACCESS_TOKEN_EXPIRED",
  "errorMessage": "Session timeout. Please log in back.",
  "errorTime": "2025-11-29T14:30:45.123456789"
}
```
**Action:** Auto-redirect to login

---

### Example 2: Validation Failed
```json
{
  "apiPath": "uri=/api/auth/onboard",
  "httpStatus": 400,
  "errorCode": "VALIDATION_FAILED",
  "errorMessage": "Validation failed.",
  "errorTime": "2025-11-29T14:30:45.123456789",
  "fieldErrors": [
    {
      "field": "username",
      "rejectedValue": "ab",
      "message": "Username must be at least 3 characters"
    },
    {
      "field": "dateOfBirth",
      "rejectedValue": "2030-01-01",
      "message": "Date of birth must be in the past"
    }
  ]
}
```
**Action:** Highlight invalid fields + show error messages

---

### Example 3: Blocked Relationship
```json
{
  "apiPath": "uri=/api/profile/000708.abc123",
  "httpStatus": 403,
  "errorCode": "PROFILE_BLOCKED_RELATIONSHIP",
  "errorMessage": "Cannot view profile - blocked relationship exists.",
  "errorTime": "2025-11-29T14:30:45.123456789"
}
```
**Action:** Show alert + navigate back

---

### Example 4: App Update Required
```json
{
  "apiPath": "uri=/api/home",
  "httpStatus": 426,
  "errorCode": "INVALID_APP_VERSION",
  "errorMessage": "Invalid app version. Please update your app.",
  "errorTime": "2025-11-29T14:30:45.123456789"
}
```
**Action:** Show blocking modal with "Update Now" button

---

## 📞 Support & Questions

If you encounter:
- Undocumented error codes
- Unexpected error responses
- Questions about error handling

Contact: Backend Team

**Last Updated:** December 6, 2025  
**Version:** 1.1  
**Backend API Version:** Compatible with v1.0+

---

## ✅ Checklist for iOS Implementation

- [ ] Create `ErrorResponse` and `FieldError` models
- [ ] Implement `ErrorHandler` class with automated actions
- [ ] Integrate error handling in `APIClient`
- [ ] Implement token refresh logic
- [ ] Handle `ACCESS_TOKEN_EXPIRED` → auto token refresh
- [ ] Handle `REFRESH_TOKEN_EXPIRED` → force logout
- [ ] Handle `INVALID_APP_VERSION` → blocking update modal
- [ ] Handle `REFRESH_TOKEN_REPLAY` → security alert
- [ ] Handle `VALIDATION_FAILED` → highlight form fields
- [ ] Handle `PROFILE_BLOCKED_RELATIONSHIP` → go back
- [ ] Handle `MATCHING_NO_RESULTS` → empty state UI
- [ ] Handle `CHATROOM_NOT_FOUND` → remove from cache + go back
- [ ] Handle `CHATROOM_NOT_PARTICIPANT` → remove from list + go back
- [ ] Handle `CHAT_WEBSOCKET_AUTH_FAILED` → refresh token + reconnect
- [ ] Handle `CHAT_SEND_FAILED` → mark message failed + retry option
- [ ] Implement WebSocket reconnection with exponential backoff
- [ ] Add `Accept-Language` header for localization
- [ ] Test all critical error scenarios
- [ ] Implement retry logic for 500 errors
- [ ] Add analytics tracking for errors

---

**🎉 You're now ready to implement robust error handling in the iOS app!**

