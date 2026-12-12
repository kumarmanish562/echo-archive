import React from 'react';
import { View, Text, FlatList, ScrollView, TouchableOpacity } from 'react-native';
import { useAuth } from '../contexts/AuthContext';
import styles from '../styles/dashboardStyles';

export function DashboardScreen({ navigation }: { navigation?: any }) {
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
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('Search')}
            >
              <Text style={styles.actionButtonText}>Search Knowledge Archive</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('AiHome')}
            >
              <Text style={styles.actionButtonText}>AI Cultural Assistant</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('CommunityHome')}
            >
              <Text style={styles.actionButtonText}>Community Collaboration</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('DiscoveryExplorer')}
            >
              <Text style={styles.actionButtonText}>Cultural Map & Timeline</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('DiscoverHome')}
            >
              <Text style={styles.actionButtonText}>AI Cultural Discovery</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('InteroperabilityHome')}
            >
              <Text style={styles.actionButtonText}>Institutional Integrations</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('PrivacyGovernance')}
            >
              <Text style={styles.actionButtonText}>Privacy & Cultural Rights</Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={styles.actionButton}
              onPress={() => navigation?.navigate?.('AnalyticsOverview')}
            >
              <Text style={styles.actionButtonText}>Analytics & Impact</Text>
            </TouchableOpacity>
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