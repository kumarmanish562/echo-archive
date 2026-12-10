import React, { useEffect, useState } from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { interoperabilityMobileService } from '../services/interoperabilityMobileService';
import type { MobileConnection, MobileImportItem } from '../types/interoperability';
import { formatMobileConnectionSummary } from '../utils/interoperabilityMobilePolicy';

export default function InteroperabilityHomeScreen({ navigation }: { navigation?: any }) {
  const [connections, setConnections] = useState<MobileConnection[]>([]);
  const [imports, setImports] = useState<MobileImportItem[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    interoperabilityMobileService
      .listConnections()
      .then((list) => {
        setConnections(list);
        if (list[0]) {
          interoperabilityMobileService
            .listImports(list[0].organizationId)
            .then(setImports)
            .catch(() => setImports([]));
        }
      })
      .catch(() => setError('Unable to load institutional integration status.'));
  }, []);

  async function handleReview(importId: string, approve: boolean) {
    try {
      const updated = await interoperabilityMobileService.approveImport(importId, approve);
      setImports((prev) => prev.map((j) => (j.id === importId ? updated : j)));
    } catch {
      setError('Review permission required or request failed.');
    }
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>Institutional Integrations</Text>
      <Text style={styles.sub}>Monitor repository health, pending import reviews, and IIIF resources.</Text>

      <TouchableOpacity
        style={styles.iiifBtn}
        onPress={() => navigation?.navigate?.('IiifViewer', { organizationId: connections[0]?.organizationId })}
      >
        <Text style={styles.iiifBtnText}>Open External IIIF Viewer →</Text>
      </TouchableOpacity>

      {error && <Text style={styles.error}>{error}</Text>}

      {connections.map((conn) => (
        <View key={conn.id} style={styles.card}>
          <Text style={styles.title}>{conn.connectionName}</Text>
          <Text style={styles.meta}>{formatMobileConnectionSummary(conn)}</Text>
        </View>
      ))}

      {imports.map((job) => (
        <View key={job.id} style={styles.card}>
          <Text style={styles.title}>{String(job.proposedPayload.title || job.id)}</Text>
          <Text style={styles.meta}>Status: {job.status}</Text>
          {job.status === 'PENDING_REVIEW' && (
            <View style={styles.row}>
              <TouchableOpacity style={styles.approveBtn} onPress={() => handleReview(job.id, true)}>
                <Text style={styles.approveText}>Approve Draft</Text>
              </TouchableOpacity>
              <TouchableOpacity style={styles.rejectBtn} onPress={() => handleReview(job.id, false)}>
                <Text style={styles.rejectText}>Reject</Text>
              </TouchableOpacity>
            </View>
          )}
        </View>
      ))}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f8fafc' },
  content: { padding: 16, gap: 12 },
  heading: { fontSize: 22, fontWeight: '700', color: '#0f172a' },
  sub: { fontSize: 13, color: '#475569' },
  iiifBtn: { paddingVertical: 6 },
  iiifBtnText: { color: '#0f766e', fontWeight: '600' },
  error: { color: '#b91c1c', fontSize: 13 },
  card: { backgroundColor: '#fff', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#e2e8f0', gap: 6 },
  title: { fontSize: 15, fontWeight: '600', color: '#0f172a' },
  meta: { fontSize: 12, color: '#475569' },
  row: { flexDirection: 'row', gap: 8, marginTop: 4 },
  approveBtn: { backgroundColor: '#059669', paddingHorizontal: 10, paddingVertical: 6, borderRadius: 6 },
  approveText: { color: '#fff', fontSize: 12, fontWeight: '600' },
  rejectBtn: { borderWidth: 1, borderColor: '#dc2626', paddingHorizontal: 10, paddingVertical: 6, borderRadius: 6 },
  rejectText: { color: '#dc2626', fontSize: 12, fontWeight: '600' }
});
