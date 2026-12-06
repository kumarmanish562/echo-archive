import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { communityMobileService } from '../services/communityMobileService';
import type { MobileDiscussion, MobileNotification } from '../types/community';

export function CommunityHomeScreen({ navigation }: { navigation: any }) {
  const [discussions, setDiscussions] = useState<MobileDiscussion[]>([]);
  const [notifications, setNotifications] = useState<MobileNotification[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  async function loadAll() {
    setLoading(true);
    setError(null);
    try {
      const [dList, nList] = await Promise.all([
        communityMobileService.listDiscussions(),
        communityMobileService.listNotifications(),
      ]);
      setDiscussions(dList);
      setNotifications(nList);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to reach community service');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadAll();
  }, []);

  const unread = notifications.filter((n) => !n.readAt).length;

  return (
    <View style={styles.container}>
      <View style={styles.headerCard}>
        <Text style={styles.title}>Community Collaboration</Text>
        <Text style={styles.subtitle}>Unread notifications: {unread}</Text>
        <TouchableOpacity
          style={styles.primaryBtn}
          onPress={() => navigation.navigate('ContributionForm')}
        >
          <Text style={styles.primaryBtnText}>+ Propose Knowledge Contribution</Text>
        </TouchableOpacity>
      </View>

      {error && (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>{error}</Text>
          <TouchableOpacity onPress={() => void loadAll()}>
            <Text style={styles.retryText}>Retry</Text>
          </TouchableOpacity>
        </View>
      )}

      {loading ? (
        <ActivityIndicator size="large" color="#2563EB" style={{ marginTop: 24 }} />
      ) : (
        <FlatList
          data={discussions}
          keyExtractor={(item) => item.id}
          ListEmptyComponent={<Text style={styles.emptyText}>No community discussions yet.</Text>}
          renderItem={({ item }) => (
            <TouchableOpacity
              style={styles.card}
              onPress={() => navigation.navigate('DiscussionDetail', { discussion: item })}
            >
              <Text style={styles.cardTitle}>{item.title}</Text>
              <Text style={styles.meta}>{item.category} · {item.status}</Text>
            </TouchableOpacity>
          )}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 16 },
  headerCard: { backgroundColor: '#ECFDF5', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#A7F3D0', marginBottom: 12 },
  title: { fontSize: 18, fontWeight: '700', color: '#065F46' },
  subtitle: { fontSize: 12, color: '#047857', marginTop: 4, marginBottom: 10 },
  primaryBtn: { backgroundColor: '#059669', borderRadius: 8, paddingVertical: 10, alignItems: 'center' },
  primaryBtnText: { color: '#FFFFFF', fontWeight: '600' },
  errorBox: { backgroundColor: '#FEE2E2', padding: 10, borderRadius: 8, marginBottom: 10, flexDirection: 'row', justifyContent: 'space-between' },
  errorText: { color: '#991B1B', fontSize: 12, flex: 1 },
  retryText: { color: '#1D4ED8', fontWeight: '700', marginLeft: 8 },
  card: { backgroundColor: '#FFFFFF', padding: 14, borderRadius: 8, marginBottom: 8, borderWidth: 1, borderColor: '#E5E7EB' },
  cardTitle: { fontSize: 15, fontWeight: '600', color: '#111827' },
  meta: { fontSize: 12, color: '#6B7280', marginTop: 4 },
  emptyText: { textAlign: 'center', color: '#6B7280', marginTop: 28 },
});

export default CommunityHomeScreen;
