import React, { useEffect } from 'react';
import { View, Text, ActivityIndicator } from 'react-native';
import { useRoute } from '@react-navigation/native';
import { useAuth } from '../contexts/AuthContext';

export function CallbackScreen() {
  const { handleCallback, loading, error } = useAuth();
  const route = useRoute();

  useEffect(() => {
    const params = route.params as { code?: string };
    
    if (params.code) {
      handleCallback(params.code);
    }
  }, [route.params, handleCallback]);

  if (loading) {
    return (
      <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center' }}>
        <ActivityIndicator size="large" color="#2563EB" />
        <Text style={{ marginTop: 16 }}>Completing sign in...</Text>
        <Text style={{ color: '#6B7280' }}>Please wait while we complete your authentication</Text>
      </View>
    );
  }

  if (error) {
    return (
      <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: 20 }}>
        <Text style={{ fontSize: 18, fontWeight: 'bold', color: '#111827' }}>Authentication Failed</Text>
        <Text style={{ color: '#6B7280', marginTop: 8 }}>{error}</Text>
      </View>
    );
  }

  return (
    <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center' }}>
      <ActivityIndicator size="large" color="#2563EB" />
      <Text style={{ marginTop: 16 }}>Redirecting...</Text>
    </View>
  );
}

export default CallbackScreen;