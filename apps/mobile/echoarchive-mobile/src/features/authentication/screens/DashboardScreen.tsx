import React from 'react';
import { View, Text, FlatList, ScrollView } from 'react-native';
import { useAuth } from '../contexts/AuthContext';
import styles from '../styles/dashboardStyles';

export function DashboardScreen() {
  const { user, organizations, logout } = useAuth();

  if (!user) {
    return (
      <View style={styles.container}>
        <Text style={styles.title}>EchoArchive</Text>
        <Text style={styles.subtitle}>Digital Cultural Heritage Platform</Text>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <ScrollView style={styles.content}>
        <View style={styles.header}>
          <Text style={styles.headerTitle}>Dashboard</Text>
          <Text style={styles.email}>{user.email}</Text>
          <Text style={styles.role}>User</Text>
        </View>

        <View style={styles.section}>
          <Text style={styles.sectionTitle}>My Organizations</Text>

          {organizations.length === 0 ? (
            <View style={styles.emptyState}>
              <Text style={styles.emptyText}>No organizations yet</Text>
              <Text style={styles.emptySubtext}>
                Create or join an organization to get started
              </Text>
            </View>
          ) : (
            <FlatList
              data={organizations}
              keyExtractor={(item) => item.id}
              renderItem={({ item }) => (
                <View style={styles.organizationCard}>
                  <Text style={styles.organizationName}>{item.name}</Text>
                  <Text style={styles.organizationRole}>Role: {item.role}</Text>
                </View>
              )}
            />
          )}
        </View>

        <View style={styles.section}>
          <Text style={styles.sectionTitle}>Quick Actions</Text>
          <View style={styles.actions}>
            <View style={styles.actionButton}>
              <Text style={styles.actionButtonText}>Create Organization</Text>
            </View>
            <View style={styles.actionButton}>
              <Text style={styles.actionButtonText}>Explore Collections</Text>
            </View>
          </View>
        </View>
      </ScrollView>

      <View style={styles.footer}>
        <Text style={styles.footerText}>
          © 2026 EchoArchive. All rights reserved.
        </Text>
      </View>
    </View>
  );
}

export default DashboardScreen;