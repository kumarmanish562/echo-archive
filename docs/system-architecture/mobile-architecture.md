# Mobile Application Architecture

## 1. Overview

This document details the React Native mobile application architecture for EchoArchive, focusing on offline-first design, Expo ecosystem integration, and platform-specific optimizations.

## 2. Technology Stack

### 2.1 Core Technologies
- **Framework**: React Native 0.73
- **Language**: TypeScript 5.2
- **Navigation**: Expo Router 3.5
- **UI Library**: Expo SDK 49
- **Local Storage**: SQLite 3.44
- **State Management**: Redux Toolkit
- **Image Processing**: Expo Image Manipulator
- **Camera**: Expo Camera
- **File System**: Expo File System
- **Background Tasks**: Expo Background Fetch
- **Offline Sync**: Custom implementation
- **Security**: Expo Secure Store

### 2.2 Build & Development
- **Build Tool**: EAS Build
- **Testing**: Jest + React Native Testing Library
- **Linting**: ESLint + Prettier
- **Type Checking**: TypeScript strict mode

## 3. Application Structure

```
echo-archive-mobile/
├── assets/                          # Images, fonts, icons
│   ├── images/
│   ├── fonts/
│   └── icons/
│
├── src/
│   ├── components/                  # Shared UI components
│   │   ├── layout/
│   │   ├── navigation/
│   │   ├── ui/
│   │   ├── forms/
│   │   └── media/
│   │
│   ├── features/                    # Feature-specific components
│   │   ├── user/
│   │   ├── organization/
│   │   ├── collection/
│   │   ├── record/
│   │   └── search/
│   │
│   ├── screens/                     # Screen components
│   │   ├── auth/
│   │   ├── home/
│   │   ├── collections/
│   │   ├── records/
│   │   └── profile/
│   │
│   ├── hooks/                       # Custom hooks
│   │   ├── useApi.ts
│   │   ├── useAuth.ts
│   │   ├── usePermission.ts
│   │   ├── useSyncStatus.ts
│   │   └── useOfflineState.ts
│   │
│   ├── store/                       # Redux store
│   │   ├── store.ts
│   │   ├── slices/
│   │   │   ├── authSlice.ts
│   │   │   ├── userSlice.ts
│   │   │   ├── syncSlice.ts
│   │   │   ├── offlineSlice.ts
│   │   │   └── uiSlice.ts
│   │   └── thunks/
│   │
│   ├── services/                    # API services
│   │   ├── apiClient.ts
│   │   ├── authApi.ts
│   │   ├── syncService.ts
│   │   └── storageService.ts
│   │
│   ├── utils/                       # Utility functions
│   │   ├── formatDate.ts
│   │   ├── formatBytes.ts
│   │   └── generateSlug.ts
│   │
│   ├── validations/                 # Form validations
│   │   ├── authSchemas.ts
│   │   └── recordSchemas.ts
│   │
│   ├── database/                    # Local database
│   │   ├── database.ts              # SQLite initialization
│   │   ├── models/                  # Database models
│   │   │   ├── User.ts
│   │   │   ├── Organization.ts
│   │   │   ├── Collection.ts
│   │   │   ├── Record.ts
│   │   │   └── Media.ts
│   │   └── queries/                 # Database queries
│   │
│   ├── constants/                   # Constants
│   │   ├── api.ts
│   │   ├── roles.ts
│   │   ├── permissions.ts
│   │   └── routes.ts
│   │
│   ├── types/                       # TypeScript types
│   │   ├── api.ts
│   │   ├── models.ts
│   │   └── database.ts
│   │
│   ├── App.tsx                      # Main app component
│   └── index.ts                     # Entry point
│
├── tests/                           # Test files
│   ├── unit/
│   └── integration/
│
├── app.json                         # Expo configuration
├── App.js                           # Main entry point ( Expo Router)
├── tsconfig.json
└── package.json
```

## 4. Offline-First Architecture

### 4.1 Data Synchronization Strategy

```typescript
// hooks/useSyncStatus.ts
export const useSyncStatus = () => {
  const [isOnline, setIsOnline] = useState(true);
  const [syncStatus, setSyncStatus] = useState<'idle' | 'syncing' | 'error'>('idle');
  const [pendingChanges, setPendingChanges] = useState<number>(0);
  
  useEffect(() => {
    const handleConnectivityChange = (status: boolean) => {
      setIsOnline(status);
      if (status && pendingChanges > 0) {
        performSync();
      }
    };
    
    NetInfo.addEventListener(handleConnectivityChange);
    return () => NetInfo.removeEventListener(handleConnectivityChange);
  }, [pendingChanges]);
  
  const performSync = async () => {
    setSyncStatus('syncing');
    try {
      await syncService.syncAllData();
      setPendingChanges(0);
      setSyncStatus('idle');
    } catch (error) {
      setSyncStatus('error');
    }
  };
  
  return { isOnline, syncStatus, pendingChanges, performSync };
};
```

### 4.2 Local Database Design (SQLite)

```typescript
// database/models/Record.ts
export class RecordModel {
  private db: SQLite.Database;
  
  constructor(db: SQLite.Database) {
    this.db = db;
    this.createTable();
  }
  
  private createTable() {
    this.db.exec(`
      CREATE TABLE IF NOT EXISTS records (
        id TEXT PRIMARY KEY,
        collection_id TEXT NOT NULL,
        organization_id TEXT NOT NULL,
        title TEXT NOT NULL,
        description TEXT,
        status TEXT DEFAULT 'draft',
        metadata TEXT,
        is_public INTEGER DEFAULT 0,
        access_level TEXT DEFAULT 'private',
        created_at TEXT,
        updated_at TEXT,
        is_deleted INTEGER DEFAULT 0,
        sync_status TEXT DEFAULT 'local', -- local, syncing, synced, failed
        server_version INTEGER DEFAULT 0,
        local_changes TEXT -- JSON of pending changes
      )
    `);
  }
  
  async insert(record: Record): Promise<void> {
    await this.db.runAsync(
      `INSERT INTO records 
       (id, collection_id, organization_id, title, description, status, 
        metadata, is_public, access_level, created_at, updated_at, 
        sync_status, server_version)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [
        record.id,
        record.collectionId,
        record.organizationId,
        record.title,
        record.description,
        record.status,
        JSON.stringify(record.metadata),
        record.isPublic ? 1 : 0,
        record.accessLevel,
        record.createdAt,
        record.updatedAt,
        'local',
        0
      ]
    );
  }
  
  async update(record: Record): Promise<void> {
    await this.db.runAsync(
      `UPDATE records SET 
       title = ?, description = ?, status = ?, metadata = ?,
       is_public = ?, access_level = ?, updated_at = ?,
       sync_status = 'local'
       WHERE id = ?`,
      [
        record.title,
        record.description,
        record.status,
        JSON.stringify(record.metadata),
        record.isPublic ? 1 : 0,
        record.accessLevel,
        record.updatedAt,
        record.id
      ]
    );
  }
  
  async getAll(): Promise<Record[]> {
    const result = await this.db.getAllAsync<Record>(
      `SELECT * FROM records WHERE is_deleted = 0`
    );
    return result.map(item => this.deserialize(item));
  }
  
  async getPendingSync(): Promise<Record[]> {
    return await this.db.getAllAsync<Record>(
      `SELECT * FROM records WHERE sync_status IN ('local', 'failed')`
    );
  }
}
```

### 4.3 Sync State Management

```typescript
// store/slices/syncSlice.ts
interface SyncState {
  lastSync: string | null;
  isSyncing: boolean;
  pendingUploads: number;
  pendingDownloads: number;
  syncErrors: string[];
  queueStatus: QueueStatus;
}

const syncSlice = createSlice({
  name: 'sync',
  initialState: {
    lastSync: null,
    isSyncing: false,
    pendingUploads: 0,
    pendingDownloads: 0,
    syncErrors: [],
    queueStatus: 'idle'
  } as SyncState,
  reducers: {
    setSyncing: (state, action) => {
      state.isSyncing = action.payload;
    },
    addPendingUpload: (state) => {
      state.pendingUploads += 1;
      state.queueStatus = 'pending';
    },
    completeUpload: (state) => {
      state.pendingUploads -= 1;
      if (state.pendingUploads === 0) {
        state.queueStatus = 'idle';
      }
    },
    addSyncError: (state, action) => {
      state.syncErrors.push(action.payload);
    }
  }
});
```

## 5. Expo Router Navigation

### 5.1 Router Configuration

```typescript
// app/_layout.tsx
export default function RootLayout() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <ReduxProvider>
          <Stack>
            <Stack.Screen 
              name="auth/index" 
              options={{ headerShown: false }}
            />
            <Stack.Screen 
              name="onboarding/index" 
              options={{ headerShown: false }}
            />
            <Stack.Screen 
              name="index" 
              options={{ 
                title: 'Discover',
                headerShown: false 
              }}
            />
            <Stack.Screen 
              name="collections/index" 
              options={{ title: 'Collections' }}
            />
            <Stack.Screen 
              name="collections/[collectionId]" 
              options={{ title: 'Collection' }}
            />
            <Stack.Screen 
              name="records/[recordId]" 
              options={{ title: 'Record' }}
            />
            <Stack.Screen 
              name="search/index" 
              options={{ title: 'Search' }}
            />
            <Stack.Screen 
              name="profile/index" 
              options={{ title: 'Profile' }}
            />
            <Stack.Screen 
              name="upload/index" 
              options={{ 
                presentation: 'modal',
                title: 'Upload'
              }}
            />
          </Stack>
        </ReduxProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}
```

### 5.2 Protected Routes

```typescript
// app/dashboard/_layout.tsx
const DashboardLayout = () => {
  const { user } = useAuth();
  
  if (!user) {
    return <Redirect href="/auth" />;
  }
  
  return (
    <Tabs>
      <Tabs.Tab 
        name="index" 
        options={{ 
          tabBarLabel: 'Home',
          tabBarIcon: ({ size, color }) => <HomeIcon size={size} color={color} />
        }}
      />
      <Tabs.Tab 
        name="collections" 
        options={{ 
          tabBarLabel: 'Collections',
          tabBarIcon: ({ size, color }) => <FolderIcon size={size} color={color} />
        }}
      />
      <Tabs.Tab 
        name="records" 
        options={{ 
          tabBarLabel: 'Records',
          tabBarIcon: ({ size, color }) => <DocumentIcon size={size} color={color} />
        }}
      />
      <Tabs.Tab 
        name="profile" 
        options={{ 
          tabBarLabel: 'Profile',
          tabBarIcon: ({ size, color }) => <UserIcon size={size} color={color} />
        }}
      />
    </Tabs>
  );
};
```

### 5.3 Deep Linking

```typescript
// app/+not-found.tsx
Linking.addNavigationHelper((state, navigate) => {
  // Handle deep links
  Linking.addEventListener('url', ({ url }) => {
    const { path, queryParams } = Linking.parse(url);
    
    if (path === '/collections/:id') {
      navigate('collections/[collectionId]', {
        collectionId: queryParams.id
      });
    }
    
    if (path === '/records/:id') {
      navigate('records/[recordId]', {
        recordId: queryParams.id
      });
    }
  });
});
```

## 6. Media Handling

### 6.1 Camera Integration

```typescript
// hooks/useCamera.ts
export const useCamera = () => {
  const [permission, requestPermission] = Camera.useCameraPermissions();
  const [facing, setFacing] = useState<Camera.FacingType>('back');
  const cameraRef = useRef<Camera>(null);
  
  const takePhoto = async (): Promise<CameraCapturedPhoto | null> => {
    if (cameraRef.current && permission?.granted) {
      try {
        const photo = await cameraRef.current.takePictureAsync({
          quality: 0.8,
          base64: false,
          exif: true
        });
        return photo;
      } catch (error) {
        console.error('Photo capture error:', error);
        return null;
      }
    }
  };
  
  const switchCamera = () => {
    setFacing(current => (current === 'back' ? 'front' : 'back'));
  };
  
  return {
    permission,
    requestPermission,
    facing,
    cameraRef,
    takePhoto,
    switchCamera
  };
};
```

### 6.2 Image Processing

```typescript
// services/imageService.ts
export const ImageService = {
  async compressImage(uri: string): Promise<string> {
    try {
      const result = await ImageManipulator.manipulateAsync(
        uri,
        [{ resize: { width: 1920 } }],
        { compress: 0.8, format: ImageManipulator.SaveFormat.JPEG }
      );
      return result.uri;
    } catch (error) {
      console.error('Image compression error:', error);
      return uri;
    }
  },
  
  async getThumbnail(uri: string): Promise<string> {
    try {
      const result = await ImageManipulator.manipulateAsync(
        uri,
        [{ resize: { width: 200, height: 200 } }],
        { compress: 0.8, format: ImageManipulator.SaveFormat.JPEG }
      );
      return result.uri;
    } catch (error) {
      console.error('Thumbnail generation error:', error);
      return uri;
    }
  },
  
  async getImageMetadata(uri: string): Promise<ImageMetadata> {
    try {
      const metadata = await ImageManipulator.getImageMetadataAsync(uri);
      return {
        width: metadata.width,
        height: metadata.height,
        mimeType: metadata.mimeType,
        orientation: metadata.orientation
      };
    } catch (error) {
      return { width: 0, height: 0, mimeType: '', orientation: 0 };
    }
  }
};
```

### 6.3 Upload Queue Management

```typescript
// services/uploadQueue.ts
class UploadQueue {
  private queue: UploadJob[] = [];
  private isProcessing = false;
  
  async addJob(job: UploadJob): Promise<void> {
    this.queue.push(job);
    await this.saveQueue();
    
    if (!this.isProcessing) {
      this.processQueue();
    }
  }
  
  async processQueue(): Promise<void> {
    if (this.isProcessing || this.queue.length === 0) {
      return;
    }
    
    this.isProcessing = true;
    
    while (this.queue.length > 0) {
      const job = this.queue[0];
      
      try {
        // Check network connectivity
        if (!(await Network.isAvailableAsync())) {
          await this.delay(60000); // Wait for network
          continue;
        }
        
        // Process upload
        await this.processUpload(job);
        
        // Remove from queue
        this.queue.shift();
        await this.saveQueue();
        
        // Update sync status
        await this.updateRecordSyncStatus(job.recordId, 'synced');
      } catch (error) {
        console.error('Upload error:', error);
        await this.updateJobStatus(job.id, 'failed');
        
        // Retry with exponential backoff
        if (job.retryCount < 3) {
          const delay = Math.pow(2, job.retryCount) * 1000;
          await this.delay(delay);
          job.retryCount += 1;
          await this.saveQueue();
        } else {
          this.queue.shift();
          await this.saveQueue();
        }
      }
    }
    
    this.isProcessing = false;
  }
  
  private async processUpload(job: UploadJob): Promise<void> {
    // Process media upload
    if (job.mediaUri) {
      const compressedUri = await ImageService.compressImage(job.mediaUri);
      await mediaApi.uploadMedia(compressedUri, job.metadata);
    }
    
    // Create record
    if (job.recordData) {
      await recordApi.createRecord(job.recordData);
    }
  }
  
  private async delay(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }
}
```

## 7. Background Synchronization

### 7.1 Background Fetch

```typescript
// services/backgroundSync.ts
export const setupBackgroundSync = async () => {
  await BackgroundFetch.registerTaskAsync('syncData', {
    minimumInterval: 900, // 15 minutes
    stopOnTerminate: false,
    startOnBoot: true
  });
  
  BackgroundFetch.addListener(async (taskId) => {
    console.log('[BackgroundFetch] Received background fetch event');
    
    try {
      const isOnline = await Network.isAvailableAsync();
      
      if (isOnline) {
        await syncService.syncData();
      }
      
      BackgroundFetch.finish(taskId);
    } catch (error) {
      console.error('[BackgroundFetch] Error:', error);
      BackgroundFetch.finish(taskId);
    }
  });
  
  const status = await BackgroundFetch.getStatusAsync();
  console.log('[BackgroundFetch] Status:', status);
};
```

### 7.2 Push Notifications

```typescript
// services/notificationService.ts
export const setupNotifications = async () => {
  // Request permissions
  const { status } = await Notifications.requestPermissionsAsync();
  
  if (status !== 'granted') {
    console.warn('Notification permissions not granted');
    return;
  }
  
  // Get token
  const token = (await Notifications.getExpoPushTokenAsync()).data;
  
  // Register device with backend
  await userApi.registerDevice(token);
  
  // Handle notifications
  Notifications.addNotificationResponseReceivedListener(response => {
    const { actionId, payload } = response.notification.request.content;
    
    if (actionId === 'open_collection') {
      Linking.openURL(`echoarchive://collections/${payload.collectionId}`);
    }
    
    if (actionId === 'open_record') {
      Linking.openURL(`echoarchive://records/${payload.recordId}`);
    }
  });
};
```

## 8. Secure Storage

### 8.1 Secure Token Storage

```typescript
// services/secureStorage.ts
export const SecureStorage = {
  async setToken(tokens: AuthTokens): Promise<void> {
    try {
      await SecureStore.setItemAsync('access_token', tokens.accessToken);
      await SecureStore.setItemAsync('refresh_token', tokens.refreshToken);
      await SecureStore.setItemAsync('expires_at', tokens.expiresAt.toString());
    } catch (error) {
      console.error('Secure storage error:', error);
    }
  },
  
  async getTokens(): Promise<AuthTokens | null> {
    try {
      const accessToken = await SecureStore.getItemAsync('access_token');
      const refreshToken = await SecureStore.getItemAsync('refresh_token');
      const expiresAt = await SecureStore.getItemAsync('expires_at');
      
      if (accessToken && refreshToken && expiresAt) {
        return {
          accessToken,
          refreshToken,
          expiresAt: parseInt(expiresAt)
        };
      }
      return null;
    } catch (error) {
      return null;
    }
  },
  
  async clearAll(): Promise<void> {
    try {
      await SecureStore.deleteItemAsync('access_token');
      await SecureStore.deleteItemAsync('refresh_token');
      await SecureStore.deleteItemAsync('expires_at');
      await SecureStore.deleteItemAsync('user_id');
      await SecureStore.deleteItemAsync('user_email');
    } catch (error) {
      console.error('Clear secure storage error:', error);
    }
  }
};
```

### 8.2 Biometric Authentication

```typescript
// hooks/useBiometricAuth.ts
export const useBiometricAuth = () => {
  const [isBiometricAvailable, setIsBiometricAvailable] = useState(false);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  
  useEffect(() => {
    checkBiometricAvailability();
  }, []);
  
  const checkBiometricAvailability = async () => {
    const isAvailable = await expoBiometric.isAvailableAsync();
    setIsBiometricAvailable(isAvailable);
  };
  
  const authenticate = async (): Promise<boolean> => {
    try {
      const isAvailable = await expoBiometric.isAvailableAsync();
      
      if (!isAvailable) {
        return false;
      }
      
      const result = await expoBiometric.authenticateAsync({
        promptMessage: 'Authenticate to access EchoArchive',
        fallbackLabel: 'Use PIN'
      });
      
      setIsAuthenticated(result.success);
      return result.success;
    } catch (error) {
      console.error('Biometric authentication error:', error);
      return false;
    }
  };
  
  return { isBiometricAvailable, isAuthenticated, authenticate };
};
```

## 9. Offline State Management

### 9.1 Offline Indicator

```typescript
// components/OfflineIndicator.tsx
export const OfflineIndicator = () => {
  const { isOnline, syncStatus, pendingChanges } = useSyncStatus();
  
  if (isOnline && syncStatus === 'idle') {
    return null;
  }
  
  return (
    <View style={styles.container}>
      {isOnline ? (
        <>
          <ActivityIndicator size="small" color="#fff" />
          <Text style={styles.text}>Syncing changes...</Text>
        </>
      ) : (
        <>
          <ExclamationTriangleIcon size={16} color="#fff" />
          <Text style={styles.text}>
            {pendingChanges > 0 
              ? `${pendingChanges} pending changes` 
              : 'Offline mode'}
          </Text>
        </>
      )}
    </View>
  );
};
```

### 9.2 Conflict Resolution

```typescript
// services/conflictResolver.ts
export class ConflictResolver {
  resolve(record: LocalRecord, serverRecord: ServerRecord): ResolvedRecord {
    const localChanges = this.parseLocalChanges(record.localChanges);
    
    // Define conflict resolution strategy
    const resolvedRecord: ResolvedRecord = {
      ...serverRecord,
      ...localChanges,
      id: record.id,
      syncStatus: 'synced',
      serverVersion: serverRecord.version,
      updatedAt: new Date().toISOString()
    };
    
    // Resolve specific field conflicts
    if (record.syncStatus === 'local' && serverRecord.version > record.serverVersion) {
      // Server has newer version - merge carefully
      resolvedRecord.title = localChanges.title || serverRecord.title;
      resolvedRecord.description = localChanges.description || serverRecord.description;
    }
    
    return resolvedRecord;
  }
  
  private parseLocalChanges(localChangesJson: string): Partial<Record> {
    try {
      return JSON.parse(localChangesJson);
    } catch (error) {
      return {};
    }
  }
}
```

## 10. Camera Permissions & Usage

### 10.1 Permission Requests

```typescript
// hooks/usePermissions.ts
export const usePermissions = () => {
  const [cameraPermission, requestCameraPermission] = Camera.useCameraPermissions();
  const [mediaLibraryPermission, requestMediaLibraryPermission] = MediaLibrary.usePermissions();
  const [microphonePermission, requestMicrophonePermission] = Audio.usePermissions();
  
  const requestPermissions = async () => {
    const permissions = {
      camera: cameraPermission?.granted || false,
      mediaLibrary: mediaLibraryPermission?.granted || false,
      microphone: microphonePermission?.granted || false
    };
    
    if (!permissions.camera) {
      await requestCameraPermission();
    }
    
    if (!permissions.mediaLibrary) {
      await requestMediaLibraryPermission();
    }
    
    if (!permissions.microphone) {
      await requestMicrophonePermission();
    }
    
    return {
      camera: (await Camera.getCameraPermissionsAsync()).granted,
      mediaLibrary: (await MediaLibrary.getPermissionsAsync()).granted,
      microphone: (await Audio.getPermissionsAsync()).granted
    };
  };
  
  return {
    cameraPermission,
    mediaLibraryPermission,
    microphonePermission,
    requestPermissions
  };
};
```

### 10.2 Permission Handling in Components

```typescript
// components/CameraButton.tsx
export const CameraButton = ({ onCapture }: { onCapture: (photo: CameraCapturedPhoto) => void }) => {
  const { cameraPermission, requestCameraPermission } = usePermissions();
  
  const handlePress = async () => {
    if (!cameraPermission?.granted) {
      const permissions = await requestCameraPermission();
      if (!permissions.camera) {
        Alert.alert('Permission Required', 'Camera permission is needed to take photos');
        return;
      }
    }
    
    // Open camera
    // Capture photo
  };
  
  if (!cameraPermission) {
    return <LoadingSpinner />;
  }
  
  return (
    <TouchableOpacity onPress={handlePress} style={styles.button}>
      <CameraIcon size={24} color="#fff" />
    </TouchableOpacity>
  );
};
```

## 11. Performance Optimization

### 11.1 List Optimization

```typescript
// hooks/useVirtualList.ts
export const useVirtualList = <T,>(items: T[], itemHeight: number) => {
  const [visibleItems, setVisibleItems] = useState<T[]>([]);
  const [start, setStart] = useState(0);
  const [height, setHeight] = useState(0);
  const containerRef = useRef<View>(null);
  
  const calculateVisibleItems = useCallback(() => {
    const windowHeight = height;
    const startIndex = Math.floor(start / itemHeight);
    const endIndex = Math.min(startIndex + Math.ceil(windowHeight / itemHeight) + 1, items.length);
    
    setVisibleItems(items.slice(startIndex, endIndex));
  }, [items, start, height, itemHeight]);
  
  useEffect(() => {
    calculateVisibleItems();
  }, [calculateVisibleItems]);
  
  return { visibleItems, start, setStart, height, setHeight, containerRef };
};
```

### 11.2 Image Caching

```typescript
// services/imageCache.ts
export const ImageCache = {
  async cacheImage(uri: string): Promise<string> {
    const filename = uri.substring(uri.lastIndexOf('/') + 1);
    const cacheDir = FileSystem.cacheDirectory;
    const cachePath = `${cacheDir}${filename}`;
    
    try {
      const fileInfo = await FileSystem.getInfoAsync(cachePath);
      
      if (fileInfo.exists) {
        return cachePath;
      }
      
      const result = await FileSystem.downloadAsync(uri, cachePath);
      return result.uri;
    } catch (error) {
      console.error('Image cache error:', error);
      return uri;
    }
  },
  
  async clearCache(): Promise<void> {
    try {
      const cacheDir = FileSystem.cacheDirectory;
      const files = await FileSystem.readDirectoryAsync(cacheDir);
      
      for (const file of files) {
        await FileSystem.deleteAsync(`${cacheDir}${file}`);
      }
    } catch (error) {
      console.error('Cache clear error:', error);
    }
  }
};
```

## 12. Testing Strategy

### 12.1 Component Testing

```typescript
// tests/screens/RecordScreen.test.tsx
describe('RecordScreen', () => {
  it('renders record information correctly', () => {
    render(<RecordScreen route={{ params: { recordId: 'test-id' } }} />);
    
    expect(screen.getByText('Test Record')).toBeInTheDocument();
    expect(screen.getByText('Test Description')).toBeInTheDocument();
  });
  
  it('handles edit mode', async () => {
    render(<RecordScreen route={{ params: { recordId: 'test-id' } }} />);
    
    fireEvent.press(screen.getByText('Edit'));
    expect(screen.getByPlaceholderText('Edit title')).toBeInTheDocument();
  });
});
```

### 12.2 Integration Testing

```typescript
// tests/integration/RecordCreation.test.tsx
describe('Record Creation Flow', () => {
  it('creates and saves record locally', async () => {
    render(<UploadScreen />);
    
    // Mock camera capture
    const photo = { uri: 'mock-uri', width: 1920, height: 1080 };
    jest.spyOn(Camera.prototype, 'takePictureAsync').mockResolvedValue(photo);
    
    // Take photo
    fireEvent.press(screen.getByText('Take Photo'));
    
    // Fill form
    await userEvent.type(screen.getByPlaceholderText('Title'), 'Test Record');
    
    // Submit
    fireEvent.press(screen.getByText('Upload'));
    
    // Verify local save
    expect(screen.getByText('1 pending changes')).toBeInTheDocument();
  });
});
```

## 13. Build Configuration

### 13.1 EAS Build

```json
// app.json
{
  "expo": {
    "name": "EchoArchive Mobile",
    "slug": "echoarchive-mobile",
    "version": "1.0.0",
    "platforms": ["ios", "android"],
    "plugins": [
      [
        "expo-camera",
        {
          "cameraPermission": "Allow EchoArchive to access your camera for capturing cultural heritage content."
        }
      ],
      [
        "expo-image-picker",
        {
          "photosPermission": "Allow EchoArchive to access your photos to upload cultural heritage content."
        }
      ],
      [
        "expo-media-library",
        {
          "photosPermission": "Allow EchoArchive to save photos to your gallery.",
          "savePhotosPermission": "Allow EchoArchive to save photos to your gallery.",
          "isAccessMediaLocationEnabled": true
        }
      ]
    ],
    "ios": {
      "supportsTablet": true,
      "bundleIdentifier": "com.echoarchive.mobile",
      "buildConfiguration": "Release"
    },
    "android": {
      "package": "com.echoarchive.mobile",
      "adaptiveIcon": {
        "foregroundImage": "./assets/images/adaptive-icon.png",
        "backgroundColor": "#1a56a0"
      }
    }
  }
}
```

## 14. Platform-Specific Features

### 14.1 iOS Features

```typescript
// services/iosFeatures.ts
export const iOSFeatures = {
  async request PhotoLibraryAccess() {
    const { status } = await MediaLibrary.requestPermissionsAsync();
    return status === 'granted';
  },
  
  async enable Photo Editing() {
    // iOS specific photo editing
  },
  
  async setup Quick Look() {
    // Quick Look preview for documents
  },
  
  async configure Background Refresh() {
    await BackgroundFetch.registerTaskAsync('iosBackgroundSync', {
      minimumInterval: 900,
      stopOnTerminate: false
    });
  }
};
```

### 14.2 Android Features

```typescript
// services/androidFeatures.ts
export const androidFeatures = {
  async request Storage Permissions() {
    if (Platform.Version >= 23) {
      const granted = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.READ_EXTERNAL_STORAGE,
        {
          title: 'Storage Permission',
          message: 'Allow EchoArchive to access your photos and videos.',
          buttonPositive: 'OK'
        }
      );
      return granted === PermissionsAndroid.RESULTS.GRANTED;
    }
    return true;
  },
  
  async setup Notification Channels() {
    if (Platform.Version >= 26) {
      await Notifications.setNotificationChannelGroupAsync('media', {
        id: 'media',
        name: 'Media Notifications',
        importance: Notifications.AndroidImportance.DEFAULT
      });
    }
  },
  
  async configure Download Manager() {
    // Android Download Manager integration
  }
};
```

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
