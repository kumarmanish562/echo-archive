import React, { useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useAuth } from '../../authentication/contexts/AuthContext';
import { analyticsMobileService } from '../services/analyticsMobileService';
import type { MobileContributorStats, MobilePublicAnalytics } from '../types/analytics';
import { formatSuppressedOrCount } from '../utils/analyticsMobilePolicy';

export default function AnalyticsOverviewScreen() {
  const { accessToken } = useAuth();
  const [pubStats, setPubStats] = useState<MobilePublicAnalytics | null>(null);
  const [myStats, setMyStats] = useState<MobileContributorStats | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!accessToken) return;
    setLoading(true);
    setError(null);
    Promise.all([
      analyticsMobileService.getPublicOverview(accessToken).then(setPubStats),
      analyticsMobileService.getMyContributorStats(accessToken).then(setMyStats)
    ])
      .catch(() => setError('Unable to load authorized analytics right now.'))
      .finally(() => setLoading(false));
  }, [accessToken]);

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>Preservation & Impact Insights</Text>
      <Text style={styles.sub}>Live authorized metrics (private metrics are never cached offline).</Text>

      {loading && <ActivityIndicator size="small" color="#1d4ed8" style={{ marginVertical: 12 }} />}
      {error && <Text style={styles.error}>{error}</Text>}

      {pubStats && (
        <View style={styles.card}>
          <Text style={styles.cardTitle}>Public Archive Impact</Text>
          <View style={styles.row}><Text style={styles.label}>Published Records</Text><Text style={styles.val}>{pubStats.publicPublishedRecords}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Public Collections</Text><Text style={styles.val}>{pubStats.publicCollections}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Documented Languages</Text><Text style={styles.val}>{pubStats.documentedLanguages}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Documented Regions</Text><Text style={styles.val}>{pubStats.documentedRegions}</Text></View>
          {pubStats.byLanguage.slice(0, 5).map((l) => (
            <View key={l.dimensionKey} style={styles.row}>
              <Text style={styles.subLabel}>{l.dimensionLabel}</Text>
              <Text style={styles.subVal}>{formatSuppressedOrCount(l.count, l.suppressed)}</Text>
            </View>
          ))}
        </View>
      )}

      {myStats && (
        <View style={styles.card}>
          <Text style={styles.cardTitle}>My Contribution Activity</Text>
          <View style={styles.row}><Text style={styles.label}>Submitted</Text><Text style={styles.val}>{myStats.submittedContributions}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Approved</Text><Text style={styles.val}>{myStats.approvedContributions}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Awaiting Review</Text><Text style={styles.val}>{myStats.pendingReviewContributions}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Discussions & Comments</Text><Text style={styles.val}>{myStats.discussionsAndComments}</Text></View>
          <View style={styles.row}><Text style={styles.label}>Annotations</Text><Text style={styles.val}>{myStats.annotationsCreated}</Text></View>
        </View>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f8fafc' },
  content: { padding: 16, gap: 12 },
  heading: { fontSize: 20, fontWeight: '700', color: '#0f172a' },
  sub: { fontSize: 12, color: '#475569' },
  error: { fontSize: 13, color: '#b91c1c' },
  card: { backgroundColor: '#fff', borderRadius: 10, padding: 14, borderWidth: 1, borderColor: '#e2e8f0', gap: 6 },
  cardTitle: { fontSize: 15, fontWeight: '700', color: '#1e3a8a', marginBottom: 4 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 3 },
  label: { fontSize: 13, color: '#334155' },
  val: { fontSize: 13, fontWeight: '700', color: '#0f172a' },
  subLabel: { fontSize: 12, color: '#64748b' },
  subVal: { fontSize: 12, color: '#334155', fontWeight: '600' }
});
