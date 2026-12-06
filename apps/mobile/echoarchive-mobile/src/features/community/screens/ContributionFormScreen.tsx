import React, { useEffect, useState } from 'react';
import { FlatList, StyleSheet, Text, TextInput, TouchableOpacity, View } from 'react-native';
import { communityMobileService } from '../services/communityMobileService';
import type { MobileContribution } from '../types/community';
import { buildSubmissionIdempotencyKey, formatContributionLabel } from '../utils/communityMobileUtils';

export function ContributionFormScreen() {
  const [recordId, setRecordId] = useState('');
  const [title, setTitle] = useState('');
  const [note, setNote] = useState('');
  const [items, setItems] = useState<MobileContribution[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  async function loadList() {
    try {
      setItems(await communityMobileService.listContributions());
    } catch {
      // ignore if empty
    }
  }

  useEffect(() => {
    void loadList();
  }, []);

  async function handleSubmit() {
    if (!recordId.trim() || !title.trim() || !note.trim()) return;
    setError(null);
    setStatusMsg(null);
    try {
      const idemKey = buildSubmissionIdempotencyKey(recordId.trim(), title.trim(), String(Date.now()));
      await communityMobileService.submitContribution({
        archiveRecordId: recordId.trim(),
        contributionType: 'CULTURAL_CONTEXT',
        title: title.trim(),
        note: note.trim(),
        idempotencyKey: idemKey,
      });
      setTitle('');
      setNote('');
      setStatusMsg('Submitted cleanly for archivist review.');
      await loadList();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Submission failed');
    }
  }

  return (
    <View style={styles.container}>
      <Text style={styles.heading}>Propose Cultural Contribution</Text>
      <TextInput style={styles.input} value={recordId} onChangeText={setRecordId} placeholder="Archive Record UUID..." />
      <TextInput style={styles.input} value={title} onChangeText={setTitle} placeholder="Proposal title..." />
      <TextInput style={styles.textArea} value={note} onChangeText={setNote} placeholder="Cultural context or correction..." multiline />
      <TouchableOpacity style={styles.submitBtn} onPress={() => void handleSubmit()}>
        <Text style={styles.submitText}>Submit Proposal</Text>
      </TouchableOpacity>

      {error && <Text style={styles.error}>{error}</Text>}
      {statusMsg && <Text style={styles.success}>{statusMsg}</Text>}

      <Text style={styles.subheading}>My Contributions</Text>
      <FlatList
        data={items}
        keyExtractor={(i) => i.id}
        renderItem={({ item }) => (
          <View style={styles.card}>
            <Text style={styles.cardTitle}>{item.title}</Text>
            <Text style={styles.meta}>{formatContributionLabel(item.status)}</Text>
          </View>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 16 },
  heading: { fontSize: 18, fontWeight: '700', color: '#111827', marginBottom: 10 },
  subheading: { fontSize: 14, fontWeight: '700', color: '#374151', marginTop: 16, marginBottom: 8 },
  input: { backgroundColor: '#FFFFFF', borderWidth: 1, borderColor: '#D1D5DB', borderRadius: 8, padding: 10, marginBottom: 8 },
  textArea: { backgroundColor: '#FFFFFF', borderWidth: 1, borderColor: '#D1D5DB', borderRadius: 8, padding: 10, minHeight: 80, marginBottom: 10 },
  submitBtn: { backgroundColor: '#059669', borderRadius: 8, paddingVertical: 12, alignItems: 'center' },
  submitText: { color: '#FFFFFF', fontWeight: '600' },
  error: { color: '#991B1B', fontSize: 12, marginTop: 8 },
  success: { color: '#065F46', fontSize: 12, marginTop: 8 },
  card: { backgroundColor: '#FFFFFF', padding: 12, borderRadius: 8, borderWidth: 1, borderColor: '#E5E7EB', marginBottom: 8 },
  cardTitle: { fontSize: 14, fontWeight: '600', color: '#111827' },
  meta: { fontSize: 12, color: '#6B7280', marginTop: 4 },
});

export default ContributionFormScreen;
