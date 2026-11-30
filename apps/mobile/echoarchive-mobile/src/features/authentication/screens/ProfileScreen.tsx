import React, { useState } from 'react';
import { View, Text, TextInput, Button, ScrollView } from 'react-native';
import { useAuth } from '../contexts/AuthContext';
import styles from '../styles/profileStyles';

export function ProfileScreen() {
  const { user, loading } = useAuth();
  const [displayName, setDisplayName] = useState(user?.displayName || '');

  if (loading) {
    return (
      <View style={styles.container}>
        <Text style={styles.title}>Loading...</Text>
      </View>
    );
  }

  if (!user) {
    return (
      <View style={styles.container}>
        <Text style={styles.title}>Not authenticated</Text>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <ScrollView style={styles.content}>
        <View style={styles.header}>
          <Text style={styles.title}>User Profile</Text>
          <Text style={styles.subtitle}>Personal information and preferences</Text>
        </View>

        <View style={styles.form}>
          <View style={styles.formGroup}>
            <Text style={styles.label}>Email</Text>
            <Text style={styles.value}>{user.email}</Text>
          </View>

          <View style={styles.formGroup}>
            <Text style={styles.label}>Display Name</Text>
            <TextInput
              style={styles.input}
              value={displayName}
              onChangeText={setDisplayName}
              placeholder="Enter your display name"
            />
          </View>

          <View style={styles.formGroup}>
            <Text style={styles.label}>Preferred Language</Text>
            <Text style={styles.value}>English</Text>
          </View>
        </View>

        <View style={styles.actions}>
          <Button title="Save Profile" color="#2563EB" />
        </View>
      </ScrollView>
    </View>
  );
}

export default ProfileScreen;