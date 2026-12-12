import React, { useState } from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { authService } from '../../authentication/services/authService';

const API_BASE = process.env.EXPO_PUBLIC_API_URL || 'http://localhost:8080/api/v1';

export default function PrivacyGovernanceScreen() {
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function handleExport() {
    setError(null);
    try {
      const token = await authService.getAccessToken();
      const res = await fetch(`${API_BASE}/governance/privacy/exports`, {
        method: 'POST',
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });
      if (!res.ok) throw new Error('Export failed');
      const data = await res.json();
      setStatusMessage(`Export generated (${data.status}, ID: ${data.id})`);
    } catch {
      setError('Unable to generate personal data export right now.');
    }
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>Privacy & Cultural Rights</Text>
      <Text style={styles.info}>
        Sensitive or restricted archive content is never stored in offline mobile cache.
      </Text>
      {error && <Text style={styles.error}>{error}</Text>}
      {statusMessage && <Text style={styles.success}>{statusMessage}</Text>}
      <View style={styles.card}>
        <Text style={styles.title}>Personal Contribution Data Export</Text>
        <TouchableOpacity style={styles.btn} onPress={handleExport}>
          <Text style={styles.btnText}>Generate Data Export</Text>
        </TouchableOpacity>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f8fafc' },
  content: { padding: 16, gap: 12 },
  heading: { fontSize: 22, fontWeight: '700', color: '#0f172a' },
  info: { fontSize: 13, color: '#475569' },
  error: { color: '#b91c1c', fontSize: 13 },
  success: { color: '#047857', fontSize: 13 },
  card: { backgroundColor: '#fff', padding: 14, borderRadius: 10, borderWidth: 1, borderColor: '#e2e8f0', gap: 10 },
  title: { fontSize: 15, fontWeight: '600', color: '#0f172a' },
  btn: { backgroundColor: '#4f46e5', padding: 10, borderRadius: 8, alignItems: 'center' },
  btnText: { color: '#fff', fontWeight: '600' }
});
