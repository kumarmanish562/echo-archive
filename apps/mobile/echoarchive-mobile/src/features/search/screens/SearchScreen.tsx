import React, { useState } from 'react';
import {
  View,
  Text,
  TextInput,
  TouchableOpacity,
  FlatList,
  ActivityIndicator,
  StyleSheet,
} from 'react-native';
import { mobileSearchService } from '../services/searchService';
import type { MobileGroupedResult, SearchMode } from '../types/search';

const MODES: SearchMode[] = ['HYBRID', 'SEMANTIC', 'KEYWORD'];
const LANGUAGES = [
  { code: '', label: 'All' },
  { code: 'en', label: 'EN' },
  { code: 'hi', label: 'HI' },
  { code: 'hne', label: 'HNE' },
  { code: 'ta', label: 'TA' },
];

export function SearchScreen({ navigation }: { navigation: any }) {
  const [query, setQuery] = useState('');
  const [mode, setMode] = useState<SearchMode>('HYBRID');
  const [languageCode, setLanguageCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [results, setResults] = useState<MobileGroupedResult[]>([]);
  const [hasSearched, setHasSearched] = useState(false);

  async function executeSearch() {
    setLoading(true);
    setError(null);
    setHasSearched(true);
    try {
      const response = await mobileSearchService.search({
        query: query.trim(),
        mode,
        languageCode: languageCode || undefined,
        allowPublicCache: true,
      });
      setResults(response.results);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Search failed');
    } finally {
      setLoading(false);
    }
  }

  return (
    <View style={styles.container}>
      <View style={styles.searchBarRow}>
        <TextInput
          style={styles.input}
          value={query}
          onChangeText={setQuery}
          placeholder="Search cultural archive..."
          returnKeyType="search"
          onSubmitEditing={() => void executeSearch()}
        />
        <TouchableOpacity style={styles.searchButton} onPress={() => void executeSearch()}>
          <Text style={styles.searchButtonText}>Go</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.filterRow}>
        {MODES.map((m) => (
          <TouchableOpacity
            key={m}
            style={[styles.chip, mode === m && styles.chipActive]}
            onPress={() => setMode(m)}
          >
            <Text style={[styles.chipText, mode === m && styles.chipTextActive]}>{m}</Text>
          </TouchableOpacity>
        ))}
      </View>

      <View style={styles.filterRow}>
        {LANGUAGES.map((l) => (
          <TouchableOpacity
            key={l.code || 'all'}
            style={[styles.chip, languageCode === l.code && styles.chipActive]}
            onPress={() => setLanguageCode(l.code)}
          >
            <Text style={[styles.chipText, languageCode === l.code && styles.chipTextActive]}>{l.label}</Text>
          </TouchableOpacity>
        ))}
      </View>

      {loading && <ActivityIndicator size="large" color="#2563EB" style={{ marginTop: 24 }} />}

      {error && (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>{error}</Text>
        </View>
      )}

      {!loading && !error && hasSearched && results.length === 0 && (
        <Text style={styles.emptyText}>No permitted results found.</Text>
      )}

      <FlatList
        data={results}
        keyExtractor={(item) => item.groupId}
        renderItem={({ item }) => {
          const topChunk = item.chunks[0];
          const ref = topChunk?.sourceReference;
          return (
            <TouchableOpacity
              style={styles.card}
              onPress={() => {
                if (ref) {
                  navigation.navigate('SourceDetail', {
                    sourceType: ref.sourceType,
                    sourceId: ref.sourceId,
                    title: item.title,
                    pageNumber: ref.pageNumber,
                    startTimeMs: ref.startTimeMs,
                  });
                }
              }}
            >
              <Text style={styles.cardTitle}>{item.title}</Text>
              <Text style={styles.metaText}>
                {item.primaryLanguageCode.toUpperCase()} · {item.provenance?.verificationStatus || 'UNVERIFIED'}
                {ref?.pageNumber ? ` · Page ${ref.pageNumber}` : ''}
                {ref?.startTimeMs !== null && ref?.startTimeMs !== undefined ? ` · ${Math.floor(ref.startTimeMs / 1000)}s` : ''}
              </Text>
              {topChunk && (
                <Text numberOfLines={3} style={styles.excerptText}>
                  {topChunk.excerpt}
                </Text>
              )}
            </TouchableOpacity>
          );
        }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 16 },
  searchBarRow: { flexDirection: 'row', gap: 8, marginBottom: 10 },
  input: {
    flex: 1,
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#D1D5DB',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
  },
  searchButton: { backgroundColor: '#2563EB', borderRadius: 8, paddingHorizontal: 16, justifyContent: 'center' },
  searchButtonText: { color: '#FFFFFF', fontWeight: '600' },
  filterRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, marginBottom: 8 },
  chip: { paddingHorizontal: 10, paddingVertical: 6, borderRadius: 16, backgroundColor: '#E5E7EB' },
  chipActive: { backgroundColor: '#2563EB' },
  chipText: { fontSize: 12, color: '#374151', fontWeight: '600' },
  chipTextActive: { color: '#FFFFFF' },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 10,
    padding: 14,
    marginTop: 10,
    borderWidth: 1,
    borderColor: '#E5E7EB',
  },
  cardTitle: { fontSize: 16, fontWeight: '700', color: '#111827' },
  metaText: { fontSize: 12, color: '#6B7280', marginTop: 4 },
  excerptText: { fontSize: 14, color: '#374151', marginTop: 8, lineHeight: 20 },
  errorBox: { backgroundColor: '#FEE2E2', padding: 12, borderRadius: 8, marginTop: 12 },
  errorText: { color: '#991B1B', fontSize: 13 },
  emptyText: { textAlign: 'center', color: '#6B7280', marginTop: 32 },
});

export default SearchScreen;
