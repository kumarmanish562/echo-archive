import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { aiMobileService } from '../services/aiMobileService';
import type { MobileConversation } from '../types/ai';

export function AiHomeScreen({ navigation }: { navigation: any }) {
  const [conversations, setConversations] = useState<MobileConversation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  async function loadConversations() {
    setLoading(true);
    setError(null);
    try {
      const items = await aiMobileService.listConversations();
      setConversations(items);
    } catch (err: unknown) {
      setConversations(aiMobileService.getCachedConversationHeaders());
      setError(err instanceof Error ? err.message : 'Unable to reach AI backend (offline metadata shown)');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadConversations();
  }, []);

  return (
    <View style={styles.container}>
      <View style={styles.hero}>
        <Text style={styles.heroTitle}>EchoArchive AI Discovery</Text>
        <Text style={styles.heroSubtitle}>
          Ask grounded cultural heritage questions with verified archive citations. Online connection required.
        </Text>
        <TouchableOpacity
          style={styles.newButton}
          onPress={() => navigation.navigate('AiChat', { conversationId: null, title: 'New Conversation' })}
        >
          <Text style={styles.newButtonText}>+ Start New Research Chat</Text>
        </TouchableOpacity>
      </View>

      {error && (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>{error}</Text>
          <TouchableOpacity onPress={() => void loadConversations()}>
            <Text style={styles.retryText}>Retry</Text>
          </TouchableOpacity>
        </View>
      )}

      {loading ? (
        <ActivityIndicator size="large" color="#2563EB" style={{ marginTop: 24 }} />
      ) : (
        <FlatList
          data={conversations}
          keyExtractor={(item) => item.id}
          ListEmptyComponent={
            <Text style={styles.emptyText}>No conversations yet. Start a new research chat above.</Text>
          }
          renderItem={({ item }) => (
            <TouchableOpacity
              style={styles.card}
              onPress={() => navigation.navigate('AiChat', { conversationId: item.id, title: item.title })}
            >
              <Text style={styles.cardTitle}>{item.title}</Text>
              <Text style={styles.meta}>Language: {item.preferredLanguage.toUpperCase()}</Text>
            </TouchableOpacity>
          )}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 16 },
  hero: { backgroundColor: '#EFF6FF', borderRadius: 10, padding: 14, marginBottom: 12, borderWidth: 1, borderColor: '#BFDBFE' },
  heroTitle: { fontSize: 18, fontWeight: '700', color: '#1E3A8A' },
  heroSubtitle: { fontSize: 12, color: '#1E40AF', marginTop: 4, marginBottom: 10 },
  newButton: { backgroundColor: '#2563EB', borderRadius: 8, paddingVertical: 10, alignItems: 'center' },
  newButtonText: { color: '#FFFFFF', fontWeight: '600', fontSize: 14 },
  errorBox: { backgroundColor: '#FEE2E2', padding: 10, borderRadius: 8, marginBottom: 10, flexDirection: 'row', justifyContent: 'space-between' },
  errorText: { color: '#991B1B', fontSize: 12, flex: 1 },
  retryText: { color: '#1D4ED8', fontWeight: '700', fontSize: 12, marginLeft: 8 },
  card: { backgroundColor: '#FFFFFF', padding: 14, borderRadius: 8, marginBottom: 8, borderWidth: 1, borderColor: '#E5E7EB' },
  cardTitle: { fontSize: 15, fontWeight: '600', color: '#111827' },
  meta: { fontSize: 12, color: '#6B7280', marginTop: 4 },
  emptyText: { textAlign: 'center', color: '#6B7280', marginTop: 28, fontSize: 13 },
});

export default AiHomeScreen;
