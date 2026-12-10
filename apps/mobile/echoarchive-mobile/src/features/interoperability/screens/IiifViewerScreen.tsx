import React, { useEffect, useState } from 'react';
import { Image, ScrollView, StyleSheet, Text, View } from 'react-native';
import { interoperabilityMobileService } from '../services/interoperabilityMobileService';
import type { MobileIiifManifest } from '../types/interoperability';

export default function IiifViewerScreen({ route }: { route?: any }) {
  const organizationId: string | undefined = route?.params?.organizationId;
  const [manifests, setManifests] = useState<MobileIiifManifest[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!organizationId) return;
    interoperabilityMobileService
      .listIiifManifests(organizationId)
      .then(setManifests)
      .catch(() => setError('Unable to load IIIF manifests.'));
  }, [organizationId]);

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>External IIIF Viewer</Text>
      {error && <Text style={styles.error}>{error}</Text>}
      {manifests.length === 0 ? (
        <Text style={styles.empty}>No validated IIIF manifests found for this institution.</Text>
      ) : (
        manifests.map((m) => (
          <View key={m.id} style={styles.card}>
            <Text style={styles.title}>{m.label}</Text>
            <Text style={styles.meta}>
              {m.iiifVersion} · {m.attribution || 'External Institution'}
            </Text>
            {m.canvases[0]?.imageUrl && (
              <Image source={{ uri: m.canvases[0].imageUrl }} style={styles.image} resizeMode="contain" />
            )}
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
  error: { color: '#b91c1c', fontSize: 13 },
  empty: { color: '#64748b', fontSize: 14 },
  card: { backgroundColor: '#fff', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#e2e8f0', gap: 6 },
  title: { fontSize: 16, fontWeight: '600', color: '#0f172a' },
  meta: { fontSize: 12, color: '#475569' },
  image: { width: '100%', height: 220, backgroundColor: '#0f172a', borderRadius: 8 }
});
