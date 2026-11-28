# Mobile Application Workflows

## 1. Overview

This document defines mobile-specific user journeys, offline-first requirements, and mobile interface patterns for EchoArchive mobile applications (iOS and Android).

## 2. Mobile User Journeys

### 2.1 Discovery and Exploration

#### 2.1.1 First Launch Journey
1. App installs and opens
2. Onboarding screens (3-4 slides)
3. Quick tutorial (interactive walkthrough)
4. Login or sign up prompt
5. Join existing org or create new org
6. First collection creation prompt
7. Start exploring recommended content

#### 2.1.2 Browsing Collections
1. Open app → Discover tab
2. Browse featured collections carousel
3. Swipe to see more collections
4. Tap collection to view details
5. Browse collection records
6. View record in full-screen mode
7. Save to favorites or collection
8. Share via system share sheet

#### 2.1.3 Search and Discovery
1. Tap search icon
2. Type query or select recent search
3. Browse search results
4. Filter by type/date/organization
5. Save search for later
6. Share search results

### 2.2 Content Creation

#### 2.2.1 Quick Record Creation
1. Tap "+" button
2. Select "Create Record"
3. Take photo or select from library
4. Quick metadata entry (title, description)
5. Choose collection
6. Save or submit for review
7. Return to record list

#### 2.2.2 Media Upload
1. Navigate to "Upload" screen
2. Select media from device
3. Choose collection destination
4. Add location if available
5. Review metadata extraction
6. Start upload
7. Monitor upload progress
8. Receive completion notification

### 2.3 Offline Operations

#### 2.3.1 Offline Browsing
1. Open app while offline
2. See cached content
3. View recently accessed collections
4. Access saved favorites
5. Browse local cache
6. View sync status

#### 2.3.2 Offline Content Creation
1. Create new record while offline
2. Add media from device
3. Fill metadata
4. Save as local draft
5. Sync indicator shown
6. Automatic sync when online
7. Conflict resolution if needed

## 3. Offline-First Requirements

### 3.1 Local Storage Strategy

#### 3.1.1 Database
- **ORM**: Room (Android), Core Data (iOS)
- **Sync Framework**: Conflict-free Replicated Data Types (CRDT)
- **Data Synchronization**: Delta sync with last sync timestamp

#### 3.1.2 Cached Content
- Recently accessed collections
- FAVORITES and bookmarked records
- Recent search queries
- Recently uploaded media
- Viewed record details

#### 3.1.3 User Preferences
- App settings and preferences
- Search history
- Filter preferences
- Notification settings
- Offline storage limits

### 3.2 Offline Functionality Matrix

| Feature | Online | Offline | Sync When Online |
|---------|--------|---------|------------------|
| Browse collections | ✓ | ✓ | - |
| View records | ✓ | ✓ | - |
| View media | ✓ | ✓ | - |
| Search | ✓ | ✓ | - |
| Create records | ✓ | ✓ (local draft) | ✓ |
| Edit records | ✓ | ✓ (local draft) | ✓ |
| Upload media | ✓ | ✓ (queued) | ✓ |
| Delete records | ✓ | ✓ (local) | ✓ |
| Comment on records | ✓ | ✓ (queued) | ✓ |
| Follow collections | ✓ | ✓ (queued) | ✓ |
| Export data | ✓ | Limited | - |
| Real-time notifications | ✓ | ✗ | ✓ |
| Collaborative editing | ✓ | ✗ | - |

### 3.3 Sync Strategy

#### 3.3.1 Sync Triggers
- App launch
- Network status change (offline→online)
- Manual sync button tap
- Background sync (periodic, e.g., every 4 hours)
- Collection refresh

#### 3.3.2 Sync Types
- **Full Sync**: Initial sync, manual refresh
- **Delta Sync**: Incremental changes since last sync
- **Conflict Resolution**: Last-write-wins with user override
- **Media Sync**: Upload queued media, download missing media

#### 3.3.3 Sync Status Indicators
- Sync in progress spinner
- Sync completed checkmark
- Sync error warning
- Pending changes indicator
- Out-of-sync notification

### 3.4 Storage Management

#### 3.4.1 Storage Limits
- Default: 500MB local cache
- Maximum: 2GB local cache
- Automatic cache cleanup
- User-configurable limits

#### 3.4.2 Cache Management
- Least recently used (LRU) eviction
- Priority-based retention (favorites preserved)
- Manual cache clearing
- Storage usage indicator

## 4. Camera and Microphone Permissions

### 4.1 Permission Scenarios

#### 4.1.1 Photo Capture
- **Permission**: CAMERA, WRITE_EXTERNAL_STORAGE
- **Usage**: Quick record creation, collection photos
- **Privacy**: Local processing, no automatic upload
- **Fallback**: Photo library selection

#### 4.1.2 Video Recording
- **Permission**: CAMERA, MICROPHONE, WRITE_EXTERNAL_STORAGE
- **Usage**: Video record creation
- **Privacy**: Local storage until upload
- **Quality**: Multiple quality presets (auto, low, medium, high)

#### 4.1.3 Audio Recording
- **Permission**: MICROPHONE
- **Usage**: Audio record creation, interviews
- **Privacy**: Local storage until upload
- **Format**: MP3, WAV

### 4.2 Permission Handling

#### 4.2.1 Permission Requests
- Request permissions when needed
- Explain why permission is needed
- Provide "deny with reason" option
- Guide to settings if permanently denied

#### 4.2.2 Permission Management
- Settings screen for permission control
- Per-feature permission toggles
- Auto-request on feature access
- Graceful degradation for denied permissions

## 5. Local Media Storage

### 5.1 Storage Locations

#### 5.1.1 iOS
- **App Sandbox**: `/Library/Caches/`, `/Documents/`
- **Photo Library**: Photos framework
- **Temp Directory**: `/tmp/` for processing

#### 5.1.2 Android
- **Internal Storage**: `/data/data/<package>/`
- **External Storage**: `/storage/emulated/0/Android/data/<package>/files/`
- **Media Store**: ContentProvider for photos/video

### 5.2 Media Processing

#### 5.2.1 Image Processing
- **Thumbnails**: Generate immediately
- **Optimization**: Compress for mobile
- **Format**: JPEG for photos, WebP for new captures
- **Quality**: 80% JPEG, lossless WebP

#### 5.2.2 Video Processing
- **Transcoding**: Optimize for mobile playback
- **Resolution**: Auto-adaptive (max 1080p)
- **Format**: H.264 for iOS, H.264/VP9 for Android
- **Duration**: Max 5 minutes (configurable)

#### 5.2.3 Audio Processing
- **Format**: MP3 (universal), AAC (iOS)
- **Bitrate**: 128kbps default, 320kbps high
- **Duration**: Max 30 minutes

### 5.3 Storage Optimization

#### 5.3.1 Compression
- Image compression on upload
- Video resolution downscaling
- Audio bitrate optimization
- Batch processing for efficiency

#### 5.3.2 Caching
- Progressive image loading
- Video thumbnail caching
- Audio waveform caching
- Metadata caching

## 6. Synchronization Requirements

### 6.1 Data Synchronization

#### 6.1.1 Record Sync
- **Fields**: All metadata, relationships, media
- **Conflict**: Last-write-wins with history
- **Versioning**: Incremental version numbers
- **Delta Sync**: Only changed fields

#### 6.1.2 Media Sync
- **Upload**: Queued with retry logic
- **Download**: On-demand and prefetch
- **Status**: Uploading, Uploaded, Failed
- **Resume**: Partial upload support

#### 6.1.3 Collection Sync
- **Structure**: Hierarchy and membership
- **Permissions**: Sync access control
- **Metadata**: Name, description, settings
- **Records**: Associated records

### 6.2 Background Synchronization

#### 6.2.1 iOS Background Tasks
- Background fetch (every 12-24 hours)
- Push notifications for sync triggers
- File coordination for media
- Background upload sessions

#### 6.2.2 Android Background Tasks
- WorkManager for background sync
- Firebase Cloud Messaging for triggers
- SyncAdapter (deprecated but supported)
- JobScheduler for periodic sync

### 6.3 Conflict Resolution

#### 6.3.1 Conflict Types
- **Record Modified**: Last-write-wins
- **Record Deleted**: Preservation with mark-as-deleted
- **Media Upload**: Queue-based, sequential
- **Permission Changes**: Server authoritative

#### 6.3.2 Conflict Handling
- Local modifications preserved
- Server changes merged when possible
- User notification for manual resolution
- Rollback option for recent changes

## 7. Mobile-Specific UI Components

### 7.1 Bottom Navigation

#### 7.1.1 Tab Structure
```
Home | Discover | Upload | Notifications | Profile
```

#### 7.1.2 Tab Functions
- **Home**: Quick actions, recent content
- **Discover**: Browse collections, search
- **Upload**: Quick media upload
- **Notifications**: Activity feed, alerts
- **Profile**: Account settings, favorites

### 7.2 Action Buttons

#### 7.2.1 Floating Action Button (FAB)
- **Primary Action**: Upload or create
- **Floating**: Always accessible
- **Animated**: Expand for multiple actions

#### 7.2.2 Contextual Action Bar
- **Selection mode**: When records selected
- **Bulk actions**: Delete, export, move
- **Dismissible**: Cancel selection

### 7.3 Swipe Gestures

#### 7.3.1 Collection Cards
- **Swipe Left**: Bookmark
- **Swipe Right**: Hide temporarily
- **Swipe Down**: Refresh

#### 7.3.2 Record List
- **Swipe Left**: Quick actions
- **Swipe Right**: Mark as read
- **Long Press**: Multi-select

#### 7.3.3 Media Viewer
- **Swipe Left/Right**: Next/previous media
- **Swipe Down**: Close
- **Pinch**: Zoom

### 7.4 Pull-to-Refresh
- **Collections**: Refresh collection list
- **Records**: Refresh record list
- **Search**: Re-run search query
- **Notifications**: Refresh feed

## 8. Mobile Search Experience

### 8.1 Search Interface

#### 8.1.1 Search Bar
- Persistent in header or overlay
- Voice search integration
- Recent searches
- Popular suggestions

#### 8.1.2 Search Results
- Horizontal card scroll
- Quick preview modal
- Filter chips
- Sort options

#### 8.1.3 Advanced Search
- Filter by type/date
- Organization filter
- Collection filter
- Metadata search

### 8.2 Offline Search

#### 8.2.1 Local Search
- Search cached content only
- Index for fast search
- Fuzzy matching support
- Partial result display

#### 8.2.2 Search History
- Persistent search terms
- Suggested searches
- Clear search history
- Export search history

## 9. Push Notifications

### 9.1 Notification Types

#### 9.1.1 Content Notifications
- New records in collections
- Collection updates
- Record comments
- Collaboration requests

#### 9.1.2 System Notifications
- Sync completion
- Storage warnings
- App updates
- Maintenance alerts

#### 9.1.3 Security Notifications
- New device login
- Password change
- Suspicious activity
- Session expiration

### 9.2 Notification Preferences

#### 9.2.1 Configuration
- Per-notification type control
- Quiet hours
- Vibration patterns
- Lock screen visibility

#### 9.2.2 Notification Settings
- Frequency controls
- Batched notifications
- Summary notifications
- Do not disturb

## 10. Mobile Performance Requirements

### 10.1 Launch Time
- **Cold Start**: < 3 seconds
- **Warm Start**: < 1.5 seconds
- **Hot Start**: < 1 second

### 10.2 Response Time
- **Screen Transition**: < 300ms
- **Search Results**: < 2 seconds
- **Media Load**: Progressive, first frame < 1 second
- **API Calls**: < 500ms (online)

### 10.3 Memory Usage
- **Background**: < 100MB
- **Active**: < 300MB
- **Peak**: < 500MB

### 10.4 Network Efficiency
- **Data Compression**: GZIP, image compression
- **Request Batching**: Combined API calls
- **Caching**: Local data caching
- **Progressive Loading**: Lazy load content

## 11. Platform-Specific Features

### 11.1 iOS Features

#### 11.1.1 Home Screen Quick Actions
- Search
- Recent collections
- Upload media
- Notifications

#### 11.1.2 Spotlight Search
- Index records and collections
- Search from device search
- Deep link to content

#### 11.1.3 Share Extension
- Save to EchoArchive
- Share from other apps
- Quick upload

#### 11.1.4 Widget Support
- Home screen widgets
- Today view
- Quick access to content

### 11.2 Android Features

#### 11.2.1 App Widget
- Home screen widgets
- Quick actions
- Content previews

#### 11.2.2 Deep Linking
- URL scheme support
- App Links
- Universal links

#### 11.2.3 Notifications
- Actionable notifications
- Bubble notifications (Android 11+)
- Notification channels

#### 11.2.4 Auto Backup
- Automatic data backup
- Google Drive integration
- Restore on reinstall

## 12. Mobile Accessibility

### 12.1 iOS Accessibility
- VoiceOver support
- Dynamic Type scaling
- Switch Control
- AssistiveTouch integration

### 12.2 Android Accessibility
- TalkBack support
- Touch Exploration
- Switch Access
- Voice Access

### 12.3 General Accessibility
- High contrast mode
- Font size scaling
- Screen reader labels
- Touch target sizes (min 44x44pt)

## 13. App Store Compliance

### 13.1 iOS Requirements
- App Store privacy manifest
- Background task justification
- Camera/microphone usage description
- Data tracking transparency

### 13.2 Android Requirements
- Privacy declaration
- Background execution permissions
- Storage access framework
- Target SDK compliance

## 14. Version History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2024-12-15 | Platform Team | Initial draft |
