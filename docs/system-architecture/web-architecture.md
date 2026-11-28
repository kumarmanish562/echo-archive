# Web Application Architecture

## 1. Overview

This document details the React-based web application architecture for EchoArchive, covering component structure, state management, routing, and integration patterns.

## 2. Technology Stack

### 2.1 Core Technologies
- **Framework**: React 18.2
- **Language**: TypeScript 5.2
- **Styling**: CSS Modules + Tailwind CSS
- **State Management**: Redux Toolkit
- **HTTP Client**: Axios
- **Routing**: React Router DOM 6.21
- **Form Handling**: React Hook Form
- **Validation**: Zod
- **Date Handling**: date-fns
- **Charts**: Recharts
- **Icons**: Heroicons
- **Modal/Dialogs**: Headless UI

### 2.2 Build & Development
- **Build Tool**: Vite 5.0
- **Testing**: Vitest + React Testing Library
- **Linting**: ESLint + Prettier
- **Type Checking**: TypeScript strict mode
- **CI/CD**: GitHub Actions

## 3. Application Structure

```
echo-archive-web/
├── public/                          # Static assets
│   ├── favicon.ico
│   └── robots.txt
│
├── src/
│   ├── assets/                      # Images, fonts, icons
│   │   ├── images/
│   │   ├── fonts/
│   │   └── icons/
│   │
│   ├── components/                  # Shared UI components
│   │   ├── layout/                  # Layout components
│   │   │   ├── AppLayout.tsx
│   │   │   ├── DashboardLayout.tsx
│   │   │   └── PublicLayout.tsx
│   │   ├── navigation/              # Navigation components
│   │   │   ├── Navbar.tsx
│   │   │   ├── Sidebar.tsx
│   │   │   └── Breadcrumbs.tsx
│   │   ├── ui/                      # Reusable UI components
│   │   │   ├── Button.tsx
│   │   │   ├── Input.tsx
│   │   │   ├── Card.tsx
│   │   │   ├── Modal.tsx
│   │   │   ├── Table.tsx
│   │   │   ├── Badge.tsx
│   │   │   ├── Tooltip.tsx
│   │   │   └── LoadingSpinner.tsx
│   │   ├── forms/                   # Form components
│   │   │   ├── CollectionForm.tsx
│   │   │   ├── RecordForm.tsx
│   │   │   └── MediaUpload.tsx
│   │   └── media/                   # Media viewing components
│   │       ├── ImageViewer.tsx
│   │       ├── AudioPlayer.tsx
│   │       └── DocumentViewer.tsx
│   │
│   ├── features/                    # Feature-specific components
│   │   ├── user/                    # User management features
│   │   ├── organization/            # Organization features
│   │   ├── collection/              # Collection features
│   │   ├── record/                  # Record features
│   │   └── search/                  # Search features
│   │
│   ├── pages/                       # Page components
│   │   ├── public/                  # Public pages
│   │   │   ├── HomePage.tsx
│   │   │   ├── AboutPage.tsx
│   │   │   ├── CollectionsPage.tsx
│   │   │   └── CollectionDetailPage.tsx
│   │   │   └── RecordDetailPage.tsx
│   │   ├── auth/                    # Authentication pages
│   │   │   ├── LoginPage.tsx
│   │   │   ├── RegisterPage.tsx
│   │   │   └── ForgotPasswordPage.tsx
│   │   │   └── ResetPasswordPage.tsx
│   │   ├── dashboard/               # Dashboard pages
│   │   │   ├── DashboardPage.tsx
│   │   │   ├── MyCollectionsPage.tsx
│   │   │   ├── MyRecordsPage.tsx
│   │   │   └── MyMediaPage.tsx
│   │   └── admin/                   # Admin pages
│   │       ├── UserManagementPage.tsx
│   │       └── OrganizationManagementPage.tsx
│   │
│   ├── hooks/                       # Custom hooks
│   │   ├── useApi.ts                # API hook wrapper
│   │   ├── useAuth.ts               # Authentication hook
│   │   ├── usePermission.ts         # Permission checking hook
│   │   └── useToast.ts              # Toast notification hook
│   │
│   ├── store/                       # Redux store
│   │   ├── store.ts                 # Store configuration
│   │   ├── slices/                  # Redux slices
│   │   │   ├── authSlice.ts
│   │   │   ├── userSlice.ts
│   │   │   ├── organizationSlice.ts
│   │   │   ├── collectionSlice.ts
│   │   │   ├── recordSlice.ts
│   │   │   ├── mediaSlice.ts
│   │   │   ├── searchSlice.ts
│   │   │   └── uiSlice.ts
│   │   └── thunks/                  # Async thunks
│   │       ├── authThunks.ts
│   │       ├── userThunks.ts
│   │       ├── organizationThunks.ts
│   │       └── collectionThunks.ts
│   │
│   ├── services/                    # API services
│   │   ├── apiClient.ts             # Base API client
│   │   ├── authApi.ts               # Authentication API
│   │   ├── userApi.ts               # User API
│   │   ├── organizationApi.ts       # Organization API
│   │   ├── collectionApi.ts         # Collection API
│   │   ├── recordApi.ts             # Record API
│   │   ├── mediaApi.ts              # Media API
│   │   └── searchApi.ts             # Search API
│   │
│   ├── utils/                       # Utility functions
│   │   ├── formatDate.ts
│   │   ├── formatBytes.ts
│   │   ├── sanitizeHtml.ts
│   │   ├── debounce.ts
│   │   └── generateSlug.ts
│   │
│   ├── validations/                 # Form validations
│   │   ├── authSchemas.ts
│   │   ├── collectionSchemas.ts
│   │   └── recordSchemas.ts
│   │
│   ├── constants/                   # Constants
│   │   ├── api.ts                   # API endpoints
│   │   ├── roles.ts                 # Role definitions
│   │   ├── permissions.ts           # Permission definitions
│   │   └── routes.ts                # Route constants
│   │
│   ├── routes/                      # Route configuration
│   │   ├── index.ts                 # Main route config
│   │   ├── protectedRoutes.ts       # Protected routes
│   │   └── publicRoutes.ts          # Public routes
│   │
│   ├── contexts/                    # React contexts
│   │   ├── AuthContext.tsx
│   │   ├── ThemeContext.tsx
│   │   └── PermissionContext.tsx
│   │
│   ├── types/                       # TypeScript types
│   │   ├── api.ts                   # API types
│   │   ├── models.ts                # Domain models
│   │   └── store.ts                 # Store types
│   │
│   ├── App.tsx                      # Main app component
│   ├── main.tsx                     # Application entry point
│   └── index.css                    # Global styles
│
├── tests/                           # Test files
│   ├── unit/                        # Unit tests
│   └── integration/                 # Integration tests
│
├── vite.config.ts                   # Vite configuration
├── tsconfig.json                    # TypeScript configuration
├── tailwind.config.js               # Tailwind configuration
├── postcss.config.js                # PostCSS configuration
└── .eslintrc.json                   # ESLint configuration
```

## 4. Component Architecture

### 4.1 Component Categories

#### Layout Components
- **AppLayout**: Main application shell with navigation
- **DashboardLayout**: Dashboard-specific layout
- **PublicLayout**: Public-facing layout

#### UI Components
- **Button**: Reusable button with variants
- **Input**: Form input with validation
- **Card**: Container component
- **Modal**: Modal dialog component
- **Table**: Data table with sorting and pagination
- **Badge**: Status indicator
- **Tooltip**: Tooltip component

#### Feature Components
- **CollectionManager**: Collection management interface
- **RecordEditor**: Record editing interface
- **MediaUploader**: Media upload component
- **SearchBar**: Search input with autocomplete

### 4.2 Component Design Patterns

#### Presentational vs Container Components
```typescript
// Presentational Component
interface ButtonProps {
  variant?: 'primary' | 'secondary' | 'danger';
  size?: 'small' | 'medium' | 'large';
  isLoading?: boolean;
  onClick?: () => void;
}

// Container Component
function RecordListContainer() {
  const records = useRecords();
  return <RecordListView records={records} />;
}
```

#### Compound Components
```typescript
// Modal compound components
<Modal open={isOpen} onClose={handleClose}>
  <Modal.Header title="Create Record" />
  <Modal.Body>
    <RecordForm />
  </Modal.Body>
  <Modal.Footer>
    <Button onClick={handleClose}>Cancel</Button>
    <Button variant="primary" onClick={handleSubmit}>Create</Button>
  </Modal.Footer>
</Modal>
```

## 5. State Management

### 5.1 Redux Structure

```typescript
// Store structure
{
  auth: {
    user: User | null,
    tokens: {
      accessToken: string,
      refreshToken: string
    },
    isAuthenticated: boolean,
    isLoading: boolean,
    error: string | null
  },
  user: {
    currentUser: User | null,
    users: User[],
    preferences: UserPreferences | null
  },
  organization: {
    currentOrganization: Organization | null,
    organizations: Organization[],
    members: Member[],
    settings: OrganizationSettings | null
  },
  collection: {
    collections: Collection[],
    currentCollection: Collection | null,
    collectionsByOrg: Record<string, Collection[]>
  },
  record: {
    records: Record[],
    currentRecord: Record | null,
    recordsByCollection: Record<string, Record[]>
  },
  media: {
    mediaFiles: MediaFile[],
    currentMedia: MediaFile | null,
    uploadQueue: UploadJob[]
  },
  search: {
    query: string,
    results: SearchResults[],
    filters: SearchFilters,
    facets: SearchFacets
  },
  ui: {
    theme: 'light' | 'dark' | 'auto',
    sidebarOpen: boolean,
    notifications: Notification[],
    toasts: ToastMessage[]
  }
}
```

### 5.2 Redux Slices

#### Auth Slice
```typescript
// authSlice.ts
const authSlice = createSlice({
  name: 'auth',
  initialState: {
    user: null,
    tokens: null,
    isAuthenticated: false,
    isLoading: false,
    error: null
  } as AuthState,
  reducers: {
    setCredentials: (state, action) => {
      state.user = action.payload.user;
      state.tokens = action.payload.tokens;
      state.isAuthenticated = true;
    },
    logout: (state) => {
      state.user = null;
      state.tokens = null;
      state.isAuthenticated = false;
    }
  },
  extraReducers: (builder) => {
    builder.addCase(loginUser.fulfilled, (state, action) => {
      state.isLoading = false;
      state.isAuthenticated = true;
      state.user = action.payload.user;
      state.tokens = action.payload.tokens;
    });
  }
});
```

#### Collection Slice
```typescript
// collectionSlice.ts
const collectionSlice = createSlice({
  name: 'collection',
  initialState: {
    collections: [],
    currentCollection: null,
    collectionsByOrg: {}
  } as CollectionState,
  reducers: {
    setCollections: (state, action) => {
      state.collections = action.payload;
      state.collectionsByOrg = groupBy(action.payload, 'organizationId');
    },
    setCurrentCollection: (state, action) => {
      state.currentCollection = action.payload;
    }
  }
});
```

### 5.3 Async Operations

#### Thunks
```typescript
// collectionThunks.ts
export const fetchCollections = createAsyncThunk(
  'collections/fetchCollections',
  async (organizationId: string, { rejectWithValue }) => {
    try {
      const response = await collectionApi.getCollections(organizationId);
      return response.data;
    } catch (error) {
      return rejectWithValue(error.response.data);
    }
  }
);

export const createCollection = createAsyncThunk(
  'collections/createCollection',
  async (collectionData: CreateCollectionDto, { dispatch, rejectWithValue }) => {
    try {
      const response = await collectionApi.createCollection(collectionData);
      dispatch(toastSuccess('Collection created successfully'));
      return response.data;
    } catch (error) {
      return rejectWithValue(error.response.data);
    }
  }
);
```

## 6. Routing Strategy

### 6.1 Route Configuration

```typescript
// routes/index.ts
export const publicRoutes = [
  { path: '/', element: <HomePage /> },
  { path: '/about', element: <AboutPage /> },
  { path: '/collections', element: <CollectionsPage /> },
  { path: '/collections/:collectionId', element: <CollectionDetailPage /> },
  { path: '/records/:recordId', element: <RecordDetailPage /> },
  { path: '/search', element: <SearchResultsPage /> }
];

export const protectedRoutes = [
  { path: '/dashboard', element: <DashboardPage /> },
  { path: '/my-collections', element: <MyCollectionsPage /> },
  { path: '/my-records', element: <MyRecordsPage /> },
  { path: '/my-media', element: <MyMediaPage /> },
  { path: '/collections/new', element: <CreateCollectionPage /> },
  { path: '/records/new', element: <CreateRecordPage /> }
];

export const organizationRoutes = [
  { path: '/organizations/:orgId', element: <OrganizationDashboard /> },
  { path: '/organizations/:orgId/members', element: <OrganizationMembers /> },
  { path: '/organizations/:orgId/settings', element: <OrganizationSettings /> }
];
```

### 6.2 Route Guards

```typescript
// components/ProtectedRoute.tsx
const ProtectedRoute = ({ children, requiredPermission }: { 
  children: ReactNode, 
  requiredPermission?: string 
}) => {
  const { user, isAuthenticated } = useAuth();
  const { hasPermission } = usePermission();
  
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  
  if (requiredPermission && !hasPermission(requiredPermission)) {
    return <Navigate to="/unauthorized" replace />;
  }
  
  return children;
};

// Protected routes configuration
{
  path: '/collections',
  element: (
    <ProtectedRoute>
      <MyCollectionsPage />
    </ProtectedRoute>
  )
}
```

## 7. API Client Architecture

### 7.1 Base API Client

```typescript
// services/apiClient.ts
class ApiClient {
  private axiosInstance: AxiosInstance;
  
  constructor() {
    this.axiosInstance = axios.create({
      baseURL: import.meta.env.VITE_API_URL,
      timeout: 30000,
      headers: {
        'Content-Type': 'application/json'
      }
    });
    
    // Request interceptor
    this.axiosInstance.interceptors.request.use(
      (config) => {
        const tokens = this.getTokens();
        if (tokens?.accessToken) {
          config.headers.Authorization = `Bearer ${tokens.accessToken}`;
        }
        return config;
      },
      (error) => Promise.reject(error)
    );
    
    // Response interceptor
    this.axiosInstance.interceptors.response.use(
      (response) => response,
      (error) => this.handleErrorResponse(error)
    );
  }
  
  private handleErrorResponse(error: AxiosError) {
    if (error.response?.status === 401) {
      this.refreshAccessToken();
    }
    return Promise.reject(error);
  }
}
```

### 7.2 API Service Modules

```typescript
// services/collectionApi.ts
class CollectionApi {
  async getCollections(orgId: string): Promise<AxiosResponse<Collection[]>> {
    return apiClient.get(`/organizations/${orgId}/collections`);
  }
  
  async getCollection(collectionId: string): Promise<AxiosResponse<Collection>> {
    return apiClient.get(`/collections/${collectionId}`);
  }
  
  async createCollection(data: CreateCollectionDto): Promise<AxiosResponse<Collection>> {
    return apiClient.post('/collections', data);
  }
  
  async updateCollection(
    collectionId: string, 
    data: UpdateCollectionDto
  ): Promise<AxiosResponse<Collection>> {
    return apiClient.put(`/collections/${collectionId}`, data);
  }
  
  async deleteCollection(collectionId: string): Promise<AxiosResponse<void>> {
    return apiClient.delete(`/collections/${collectionId}`);
  }
}
```

## 8. Authentication Flow

### 8.1 Authentication Components

```typescript
// contexts/AuthContext.tsx
const AuthContext = createContext<AuthContextType>({} as AuthContextType);

export const AuthProvider = ({ children }: { children: ReactNode }) => {
  const [user, setUser] = useState<User | null>(null);
  const [tokens, setTokens] = useState<AuthTokens | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  
  // Initialize auth from localStorage
  useEffect(() => {
    const savedTokens = localStorage.getItem('tokens');
    if (savedTokens) {
      setTokens(JSON.parse(savedTokens));
    }
    setIsLoading(false);
  }, []);
  
  const login = async (email: string, password: string) => {
    try {
      const response = await authApi.login({ email, password });
      setTokens(response.data);
      localStorage.setItem('tokens', JSON.stringify(response.data));
      
      const userResponse = await userApi.getCurrentUser();
      setUser(userResponse.data);
    } catch (error) {
      throw error;
    }
  };
  
  const logout = () => {
    setTokens(null);
    setUser(null);
    localStorage.removeItem('tokens');
  };
  
  return (
    <AuthContext.Provider value={{ user, tokens, isLoading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
};
```

### 8.2 Protected Routes

```typescript
// components/ProtectedRoute.tsx
export const ProtectedRoute = ({ 
  children, 
  requiredRole 
}: { 
  children: ReactNode, 
  requiredRole?: string 
}) => {
  const { user, isLoading } = useAuth();
  
  if (isLoading) {
    return <LoadingSpinner />;
  }
  
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  
  if (requiredRole && user.role !== requiredRole) {
    return <Navigate to="/unauthorized" replace />;
  }
  
  return <>{children}</>;
};
```

## 9. Theme System

### 9.1 Theme Configuration

```typescript
// constants/theme.ts
export const themes = {
  light: {
    primary: '#1a56a0',
    secondary: '#2d9d94',
    background: '#f8f9fa',
    surface: '#ffffff',
    text: '#212529',
    textMuted: '#6c757d',
    border: '#e9ecef'
  },
  dark: {
    primary: '#4d8fe0',
    secondary: '#3dbdb4',
    background: '#1a1a2e',
    surface: '#16213e',
    text: '#f8f9fa',
    textMuted: '#adb5bd',
    border: '#343a40'
  }
};
```

### 9.2 Theme Provider

```typescript
// contexts/ThemeContext.tsx
const ThemeContext = createContext<ThemeContextType>({} as ThemeContextType);

export const ThemeProvider = ({ children }: { children: ReactNode }) => {
  const [theme, setTheme] = useState<'light' | 'dark'>(() => {
    const saved = localStorage.getItem('theme');
    return saved || 'light';
  });
  
  const toggleTheme = () => {
    const newTheme = theme === 'light' ? 'dark' : 'light';
    setTheme(newTheme);
    localStorage.setItem('theme', newTheme);
  };
  
  const themeStyles = themes[theme];
  
  return (
    <ThemeContext.Provider value={{ theme, toggleTheme, styles: themeStyles }}>
      <div className={`theme-${theme}`}>
        {children}
      </div>
    </ThemeContext.Provider>
  );
};
```

## 10. Responsive Design

### 10.1 Breakpoints

```css
/* tailwind.config.js */
module.exports = {
  theme: {
    screens: {
      sm: '640px',
      md: '768px',
      lg: '1024px',
      xl: '1280px',
      '2xl': '1536px'
    }
  }
};
```

### 10.2 Responsive Components

```typescript
// hooks/useResponsive.ts
export const useResponsive = () => {
  const [isMobile, setIsMobile] = useState(false);
  
  useEffect(() => {
    const checkMobile = () => {
      setIsMobile(window.innerWidth < 768);
    };
    
    checkMobile();
    window.addEventListener('resize', checkMobile);
    
    return () => window.removeEventListener('resize', checkMobile);
  }, []);
  
  return { isMobile };
};

// Usage in component
const MyComponent = () => {
  const { isMobile } = useResponsive();
  
  return (
    <div className={isMobile ? 'mobile-view' : 'desktop-view'}>
      {/* Content */}
    </div>
  );
};
```

## 11. Form Handling

### 11.1 Form Components

```typescript
// components/forms/RecordForm.tsx
export const RecordForm = ({ 
  onSubmit, 
  initialData 
}: { 
  onSubmit: (data: RecordFormData) => void,
  initialData?: Record
}) => {
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    control
  } = useForm<RecordFormData>({
    resolver: zodResolver(recordSchema),
    defaultValues: initialData || {
      status: 'draft',
      accessLevel: 'private'
    }
  });
  
  return (
    <form onSubmit={handleSubmit(onSubmit)}>
      <Input
        label="Title"
        {...register('title')}
        error={errors.title?.message}
      />
      
      <TextArea
        label="Description"
        {...register('description')}
        error={errors.description?.message}
      />
      
      <Select
        label="Status"
        {...register('status')}
        options={statusOptions}
      />
      
      <MediaUploader
        control={control}
        name="media"
      />
      
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Saving...' : 'Save Record'}
      </Button>
    </form>
  );
};
```

## 12. Media Components

### 12.1 Image Viewer

```typescript
// components/media/ImageViewer.tsx
export const ImageViewer = ({ 
  imageUrl, 
  alt,
  showControls = true 
}: { 
  imageUrl: string,
  alt: string,
  showControls?: boolean 
}) => {
  const [zoom, setZoom] = useState(1);
  const [rotation, setRotation] = useState(0);
  
  return (
    <div className="image-viewer">
      <div 
        className="image-container"
        style={{ transform: `scale(${zoom}) rotate(${rotation}deg)` }}
      >
        <img src={imageUrl} alt={alt} />
      </div>
      
      {showControls && (
        <div className="image-controls">
          <button onClick={() => setZoom(z => Math.max(1, z - 0.2))}>-</button>
          <button onClick={() => setZoom(z => Math.min(3, z + 0.2))}>+</button>
          <button onClick={() => setRotation(r => (r + 90) % 360)}>
            Rotate
          </button>
        </div>
      )}
    </div>
  );
};
```

### 12.2 Audio Player

```typescript
// components/media/AudioPlayer.tsx
export const AudioPlayer = ({ src }: { src: string }) => {
  const audioRef = useRef<HTMLAudioElement>(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  
  const togglePlay = () => {
    if (audioRef.current) {
      if (isPlaying) {
        audioRef.current.pause();
      } else {
        audioRef.current.play();
      }
      setIsPlaying(!isPlaying);
    }
  };
  
  return (
    <div className="audio-player">
      <audio ref={audioRef} src={src} />
      
      <button onClick={togglePlay}>
        {isPlaying ? 'Pause' : 'Play'}
      </button>
      
      <div className="progress-bar">
        <div 
          className="progress" 
          style={{ width: `${(currentTime / duration) * 100}%` }}
        />
      </div>
      
      <span>{formatTime(currentTime)} / {formatTime(duration)}</span>
    </div>
  );
};
```

## 13. Search Integration

### 13.1 Search Components

```typescript
// components/search/SearchBar.tsx
export const SearchBar = () => {
  const [query, setQuery] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [results, setResults] = useState<SearchResult[]>([]);
  
  // Debounce search query
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedQuery(query);
    }, 300);
    
    return () => clearTimeout(timer);
  }, [query]);
  
  // Fetch results
  useEffect(() => {
    if (debouncedQuery) {
      searchApi.search({ query: debouncedQuery }).then(setResults);
    } else {
      setResults([]);
    }
  }, [debouncedQuery]);
  
  return (
    <div className="search-bar">
      <input
        type="text"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        placeholder="Search records..."
      />
      
      {results.length > 0 && (
        <div className="search-results">
          {results.map(result => (
            <div key={result.id}>
              <h4>{result.highlightTitle}</h4>
              <p>{result.highlightDescription}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
```

## 14. Testing Strategy

### 14.1 Component Testing

```typescript
// tests/components/RecordCard.test.tsx
describe('RecordCard', () => {
  it('renders record information correctly', () => {
    render(<RecordCard record={mockRecord} />);
    
    expect(screen.getByText('Test Record')).toBeInTheDocument();
    expect(screen.getByText('Test Description')).toBeInTheDocument();
  });
  
  it('handles click events', () => {
    const handleClick = vi.fn();
    render(<RecordCard record={mockRecord} onClick={handleClick} />);
    
    fireEvent.click(screen.getByText('Test Record'));
    expect(handleClick).toHaveBeenCalledTimes(1);
  });
});
```

### 14.2 Integration Testing

```typescript
// tests/integration/RecordCreation.test.tsx
describe('Record Creation Flow', () => {
  it('creates a new record successfully', async () => {
    render(<RecordCreationPage />);
    
    // Fill form
    await userEvent.type(screen.getByLabelText(/title/i), 'Test Record');
    await userEvent.type(screen.getByLabelText(/description/i), 'Test Description');
    
    // Submit form
    await userEvent.click(screen.getByText('Create Record'));
    
    // Verify success
    expect(screen.getByText('Record created successfully')).toBeInTheDocument();
    expect(screen.getByText('Test Record')).toBeInTheDocument();
  });
});
```

## 15. Performance Optimization

### 15.1 Code Splitting

```typescript
// routes/index.ts
const CollectionsPage = lazy(() => import('../pages/CollectionsPage'));

<Route 
  path="/collections" 
  element={
    <Suspense fallback={<LoadingSpinner />}>
      <CollectionsPage />
    </Suspense>
  } 
/>
```

### 15.2 Memoization

```typescript
// components/RecordList.tsx
const RecordList = React.memo(({ records, onClick }: RecordListProps) => {
  return (
    <div className="record-list">
      {records.map(record => (
        <RecordCard key={record.id} record={record} onClick={onClick} />
      ))}
    </div>
  );
});
```

### 15.3 Virtual Scrolling

```typescript
// hooks/useVirtualList.ts
export const useVirtualList = <T,>(items: T[], itemHeight: number) => {
  const [visibleItems, setVisibleItems] = useState<T[]>([]);
  const [start, setStart] = useState(0);
  
  // Virtual scrolling implementation
  // Only render visible items
  
  return { visibleItems, start, containerRef };
};
```

## 16. Accessibility

### 16.1 ARIA Attributes

```typescript
// components/ui/Button.tsx
interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'danger';
}

export const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  ({ variant = 'primary', children, ...props }, ref) => {
    return (
      <button
        ref={ref}
        className={`btn btn-${variant}`}
        {...props}
      >
        {children}
      </button>
    );
  }
);
Button.displayName = 'Button';
```

### 16.2 Keyboard Navigation

```typescript
// hooks/useKeyboardNavigation.ts
export const useKeyboardNavigation = (items: any[], onSelect: (item: any) => void) => {
  const [selectedIndex, setSelectedIndex] = useState(0);
  
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'ArrowDown') {
        setSelectedIndex(i => Math.min(i + 1, items.length - 1));
      } else if (e.key === 'ArrowUp') {
        setSelectedIndex(i => Math.max(i - 1, 0));
      } else if (e.key === 'Enter') {
        onSelect(items[selectedIndex]);
      }
    };
    
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [items, selectedIndex, onSelect]);
  
  return { selectedIndex };
};
```

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
