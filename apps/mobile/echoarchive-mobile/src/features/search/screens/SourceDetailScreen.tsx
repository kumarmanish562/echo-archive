import React, { useEffect, useState } from 'react';
import { View, Text, FlatList, ActivityIndicator, StyleSheet } from 'react-native';
import { mobileSearchService } from '../services/searchService';
import type { MobileMatchedChunk } from '../types/search';

export function SourceDetailScreen({ route }: { route: any }) {
  const { sourceType, sourceId, title, pageNumber, startTimeMs } = route.params;
  const [chunks, setChunks] = useState<MobileMatchedChunk[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    async function load() {
      try {
        const res = await mobileSearchService.fetchSourceChunks(sourceType, sourceId);
        setChunks(res);
      } catch (err: unknown) {
        setError(err instanceof Error ? err.message : 'Access denied or source unavailable');
      } finally {
        setLoading(false);
      }
    }
    void load();
  }, [sourceType, sourceId]);

  return (
    <View style={styles.container}>
      <Text style={styles.title}>{title || 'Source Detail'}</Text>
      <Text style={styles.subtitle}>
        {sourceType}
        {pageNumber ? ` · Target Page ${pageNumber}` : ''}
        {startTimeMs !== null && startTimeMs !== undefined ? ` · Timestamp ${Math.floor(startTimeMs / 1000)}s` : ''}
      </Text>

      {loading && <ActivityIndicator size="large" color="#2563EB" style={{ marginTop: 20 }} />}
      {error && <Text style={styles.error}>{error}</Text>}

      <FlatList
        data={chunks}
        keyExtractor={(item) => item.chunkId}
        renderItem={({ item }) => (
          <View style={styles.chunkCard}>
            <Text style={styles.chunkMeta}>
              {item.chunkType}
              {item.sourceReference?.pageNumber ? ` · Page ${item.sourceReference.pageNumber}` : ''}
              {item.sourceReference?.startTimeMs !== null && item.sourceReference?.startTimeMs !== undefined
                ? ` · ${Math.floor(item.sourceReference.startTimeMs / 1000)}s`
                : ''}
            </Text>
            <Text style={styles.chunkBody}>{item.excerpt}</Text>
          </View>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 16 },
  title: { fontSize: 18, fontWeight: '700', color: '#111827' },
  subtitle: { fontSize: 12, color: '#6B7280', marginTop: 4, marginBottom: 12 },
  chunkCard: { backgroundColor: '#FFFFFF', borderRadius: 8, padding: 12, marginBottom: 10, borderWidth: 1, borderColor: '#E5E7EB' },
  chunkMeta: { fontSize: 11, color: '#2563EB', fontWeight: '600', marginBottom: 4 },
  chunkBody: { fontSize: 14, color: '#1F2937', lineHeight: 20 },
  error: { color: '#991B1B', marginTop: 12 },
});

export default SourceDetailScreen;
