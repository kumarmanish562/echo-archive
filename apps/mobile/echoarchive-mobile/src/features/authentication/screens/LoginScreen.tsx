import React from 'react';
import { View, Text, Button, ActivityIndicator } from 'react-native';
import { useAuth } from '../contexts/AuthContext';
import styles from '../styles/authenticationStyles';

export function LoginScreen() {
  const { login, loading } = useAuth();

  if (loading) {
    return (
      <View style={styles.container}>
        <ActivityIndicator size="large" color="#2563EB" />
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <View style={styles.logoContainer}>
        <View style={styles.logo}>
          <Text style={styles.logoText}>E</Text>
        </View>
        <Text style={styles.title}>EchoArchive</Text>
        <Text style={styles.subtitle}>Digital Cultural Heritage Platform</Text>
      </View>

      <View style={styles.content}>
        <Text style={styles.welcomeText}>Welcome Back</Text>
        <Text style={styles.subtitleText}>
          Sign in to access your cultural heritage collections
        </Text>

        <Button
          title="Sign in with Keycloak"
          onPress={() => login()}
          disabled={loading}
          color="#2563EB"
        />

        <Text style={styles.termsText}>
          By signing in, you agree to our Terms of Service and Privacy Policy
        </Text>
      </View>
    </View>
  );
}

export default LoginScreen;