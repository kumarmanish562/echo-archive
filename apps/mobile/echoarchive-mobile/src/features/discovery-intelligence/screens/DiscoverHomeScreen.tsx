import React, { useEffect, useState } from 'react';
import { ScrollView, StyleSheet, Text, TextInput, TouchableOpacity, View } from 'react-native';
import { discoveryIntelligenceMobileService } from '../services/discoveryIntelligenceMobileService';
import type { MobileRecommendation } from '../types/discoveryIntelligence';
import { formatMobileDialectLabel } from '../utils/discoveryIntelligenceMobilePolicy';

export default function DiscoverHomeScreen({ navigation }: { navigation?: any }) {
  const [queryText, setQueryText] = useState('');
  const [items, setItems] = useState<MobileRecommendation[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    discoveryIntelligenceMobileService
      .getHome()
      .then((home) => setItems(home.recommendedForYou || home.recentlyAddedPublic || []))
      .catch(() => setError('Unable to load recommendations right now.'));
  }, []);

  async function handleExplore() {
    setError(null);
    try {
      const results = await discoveryIntelligenceMobileService.recommend(queryText.trim(), true);
      setItems(results);
    } catch {
      setError('Recommendation request failed.');
    }
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>AI Cultural Discovery</Text>
      <Text style={styles.subheading}>Evidence-backed recommendations with preserved dialect metadata</Text>

      <View style={styles.searchRow}>
        <TextInput
          style={styles.input}
          value={queryText}
          onChangeText={setQueryText}
          placeholder="Explore oral histories, music, festivals..."
        />
        <TouchableOpacity style={styles.button} onPress={handleExplore}>
          <Text style={styles.buttonText}>Explore</Text>
        </TouchableOpacity>
      </View>

      <TouchableOpacity style={styles.pathwayLink} onPress={() => navigation?.navigate?.('ResearchPathway')}>
        <Text style={styles.pathwayLinkText}>View Saved Research Pathways →</Text>
      </TouchableOpacity>

      {error && <Text style={styles.error}>{error}</Text>}

      {items.length === 0 ? (
        <Text style={styles.empty}>No authorized recommendations found for current filters.</Text>
      ) : (
        items.map((item) => (
          <View key={item.itemId} style={styles.card}>
            <Text style={styles.cardTitle}>{item.title}</Text>
            <Text style={styles.meta}>
              {formatMobileDialectLabel(item)} · {item.region || 'Region N/A'} · Score {Math.round(item.score * 100)}%
            </Text>
            {item.reasons[0] && (
              <Text style={styles.reason}>
                {item.reasons[0].type}: {item.reasons[0].description}
              </Text>
            )}
            <View style={styles.cardActions}>
              <TouchableOpacity
                style={styles.feedbackBtn}
                onPress={() =>
                  discoveryIntelligenceMobileService.submitFeedback(item.archiveRecordId, 'RELEVANT')
                }
              >
                <Text style={styles.feedbackText}>Relevant</Text>
              </TouchableOpacity>
            </View>
          </View>
        ))
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f8fafc' },
  content: { padding: 16, gap: 12 },
  heading: { fontSize: 22, fontWeight: '700', color: '#0f172a' },
  subheading: { fontSize: 13, color: '#475569' },
  searchRow: { flexDirection: 'row', gap: 8 },
  input: { flex: 1, backgroundColor: '#fff', borderWidth: 1, borderColor: '#cbd5e1', borderRadius: 8, paddingHorizontal: 12, paddingVertical: 8 },
  button: { backgroundColor: '#4f46e5', paddingHorizontal: 16, justifyContent: 'center', borderRadius: 8 },
  buttonText: { color: '#fff', fontWeight: '600' },
  pathwayLink: { paddingVertical: 6 },
  pathwayLinkText: { color: '#4f46e5', fontWeight: '600', fontSize: 14 },
  error: { color: '#b91c1c', fontSize: 13 },
  empty: { color: '#64748b', fontSize: 14, marginTop: 12 },
  card: { backgroundColor: '#fff', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#e2e8f0', gap: 6 },
  cardTitle: { fontSize: 16, fontWeight: '600', color: '#0f172a' },
  meta: { fontSize: 12, color: '#475569' },
  reason: { fontSize: 12, color: '#334155' },
  cardActions: { flexDirection: 'row', marginTop: 4 },
  feedbackBtn: { paddingHorizontal: 10, paddingVertical: 5, borderRadius: 6, borderWidth: 1, borderColor: '#10b981' },
  feedbackText: { fontSize: 12, color: '#047857', fontWeight: '600' }
});
