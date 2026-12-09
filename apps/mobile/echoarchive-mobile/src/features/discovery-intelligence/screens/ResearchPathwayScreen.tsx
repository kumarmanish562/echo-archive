import React, { useEffect, useState } from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { discoveryIntelligenceMobileService } from '../services/discoveryIntelligenceMobileService';
import type { MobileResearchPathway } from '../types/discoveryIntelligence';

export default function ResearchPathwayScreen() {
  const [pathways, setPathways] = useState<MobileResearchPathway[]>([]);
  const [selected, setSelected] = useState<MobileResearchPathway | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    discoveryIntelligenceMobileService
      .listPathways()
      .then(setPathways)
      .catch(() => setError('Unable to load research pathways.'));
  }, []);

  async function handleSelect(id: string) {
    try {
      const detail = await discoveryIntelligenceMobileService.getPathway(id);
      setSelected(detail);
    } catch {
      setError('You are not authorized to open this pathway.');
    }
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>Research Pathways</Text>
      <Text style={styles.notice}>
        Pathways show documented connections for exploration, not assumed common historical origin.
      </Text>
      {error && <Text style={styles.error}>{error}</Text>}

      {pathways.map((pw) => (
        <TouchableOpacity key={pw.id} style={styles.card} onPress={() => handleSelect(pw.id)}>
          <Text style={styles.cardTitle}>{pw.title}</Text>
          <Text style={styles.meta}>{pw.visibility}</Text>
        </TouchableOpacity>
      ))}

      {selected && (
        <View style={styles.detail}>
          <Text style={styles.detailTitle}>{selected.title}</Text>
          {selected.nodes.map((node) => (
            <View key={node.id} style={styles.step}>
              <Text style={styles.stepTitle}>
                {node.stepOrder}. {node.title}
              </Text>
              <Text style={styles.meta}>
                {node.originalLanguage || 'unknown'} · {node.region || 'Region N/A'}
              </Text>
            </View>
          ))}
        </View>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f8fafc' },
  content: { padding: 16, gap: 12 },
  heading: { fontSize: 22, fontWeight: '700', color: '#0f172a' },
  notice: { fontSize: 12, color: '#92400e', backgroundColor: '#fef3c7', padding: 10, borderRadius: 8 },
  error: { color: '#b91c1c', fontSize: 13 },
  card: { backgroundColor: '#fff', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#e2e8f0' },
  cardTitle: { fontSize: 16, fontWeight: '600', color: '#0f172a' },
  meta: { fontSize: 12, color: '#475569', marginTop: 2 },
  detail: { backgroundColor: '#fff', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#cbd5e1', gap: 8 },
  detailTitle: { fontSize: 17, fontWeight: '700', color: '#1e1b4b' },
  step: { paddingVertical: 4, borderBottomWidth: 1, borderBottomColor: '#f1f5f9' },
  stepTitle: { fontSize: 14, fontWeight: '600', color: '#0f172a' }
});
