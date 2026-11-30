import { Text, View, Button } from 'react-native'
import { useRouter } from 'expo-router'
import { useAuth } from '../contexts/AuthContext'
import { apiClient } from '../services/api'

export default function IndexPage() {
  const router = useRouter()
  const { user, isAuthenticated, logout } = useAuth()

  const handleSystemStatus = async () => {
    try {
      const response = await apiClient.getSystemStatus()
      console.log('System status:', response.data)
    } catch (error) {
      console.error('Failed to get system status:', error)
    }
  }

  return (
    <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: 24 }}>
      <Text style={{ fontSize: 24, fontWeight: 'bold', marginBottom: 16 }}>
        EchoArchive
      </Text>
      <Text style={{ textAlign: 'center', marginBottom: 24 }}>
        Digital Cultural Heritage Preservation Platform
      </Text>

      <Button
        title={user ? `Hello, ${user.displayName}` : 'Sign In'}
        onPress={() => router.push('/(auth)/login')}
        style={{ marginBottom: 16 }}
      />

      <Button
        title="Dashboard"
        onPress={() => router.push('/dashboard')}
        disabled={!isAuthenticated}
        style={{ marginBottom: 16 }}
      />

      <Button
        title="Collections"
        onPress={() => router.push('/collections')}
        disabled={!isAuthenticated}
        style={{ marginBottom: 16 }}
      />

      <Button
        title="Test API"
        onPress={handleSystemStatus}
        style={{ marginBottom: 16 }}
      />

      {isAuthenticated && (
        <Button
          title="Sign Out"
          onPress={logout}
          color="#ff4444"
        />
      )}
    </View>
  )
}