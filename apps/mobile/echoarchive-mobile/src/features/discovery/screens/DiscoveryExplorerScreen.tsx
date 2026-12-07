import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View
} from 'react-native';
import { useAuth } from '../../authentication/contexts/AuthContext';
import { discoveryMobileService } from '../services/discoveryMobileService';
import type { MobileGeoFeature, MobileRegion, MobileTimelineEntry } from '../types/discovery';
import { clampMapPinPosition, formatMobilePrecisionLabel } from '../utils/discoveryMobilePolicy';

const INDIA_BBOX = { west: 68, south: 6, east: 98, north: 37 };

export default function DiscoveryExplorerScreen() {
  const { accessToken } = useAuth();
  const [query, setQuery] = useState('');
  const [selectedRegionId, setSelectedRegionId] = useState<string>('');
  const [tab, setTab] = useState<'MAP' | 'TIMELINE' | 'LIST'>('MAP');
  const [regions, setRegions] = useState<MobileRegion[]>([]);
  const [features, setFeatures] = useState<MobileGeoFeature[]>([]);
  const [timeline, setTimeline] = useState<MobileTimelineEntry[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [selectedEntry, setSelectedEntry] = useState<{ title: string; subtitle: string; detail: string } | null>(null);

  useEffect(() => {
    if (!accessToken) return;
    discoveryMobileService.listRegions(accessToken).then(setRegions).catch(() => {});
  }, [accessToken]);

  async function loadDiscovery() {
    if (!accessToken) return;
    setLoading(true);
    setError(null);
    try {
      const data = await discoveryMobileService.explore(accessToken, {
        q: query,
        regionId: selectedRegionId || undefined
      });
      setFeatures(data.map?.features ?? []);
      setTimeline(data.timeline ?? []);
    } catch {
      setError('Unable to load map and timeline results. Check connection and try again.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadDiscovery();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [accessToken, selectedRegionId]);

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <Text style={styles.heading}>Cultural Map & Timeline</Text>
      <Text style={styles.subheading}>Browse authorized heritage places and periods without device GPS tracking.</Text>

      <View style={styles.searchRow}>
        <TextInput
          style={styles.input}
          value={query}
          onChangeText={setQuery}
          placeholder="Search place, folk song, manuscript..."
        />
        <Pressable style={styles.searchBtn} onPress={() => void loadDiscovery()}>
          <Text style={styles.searchBtnText}>Explore</Text>
        </Pressable>
      </View>

      {regions.length > 0 && (
        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.chipRow}>
          <Pressable
            style={[styles.chip, !selectedRegionId && styles.chipActive]}
            onPress={() => setSelectedRegionId('')}
          >
            <Text style={[styles.chipText, !selectedRegionId && styles.chipTextActive]}>All Regions</Text>
          </Pressable>
          {regions.map((r) => (
            <Pressable
              key={r.id}
              style={[styles.chip, selectedRegionId === r.id && styles.chipActive]}
              onPress={() => setSelectedRegionId(r.id)}
            >
              <Text style={[styles.chipText, selectedRegionId === r.id && styles.chipTextActive]}>{r.name}</Text>
            </Pressable>
          ))}
        </ScrollView>
      )}

      <View style={styles.tabRow}>
        {(['MAP', 'TIMELINE', 'LIST'] as const).map((t) => (
          <Pressable key={t} style={[styles.tabBtn, tab === t && styles.tabBtnActive]} onPress={() => setTab(t)}>
            <Text style={[styles.tabText, tab === t && styles.tabTextActive]}>
              {t === 'MAP' ? 'Spatial Map' : t === 'TIMELINE' ? 'Timeline' : 'Accessible List'}
            </Text>
          </Pressable>
        ))}
      </View>

      {loading && <ActivityIndicator size="small" color="#1d4ed8" style={{ marginVertical: 12 }} />}
      {error && <Text style={styles.errorText}>{error}</Text>}

      {tab === 'MAP' && (
        <View style={styles.mapCanvas}>
          {features.length === 0 ? (
            <Text style={styles.emptyText}>No authorized map locations match current filters.</Text>
          ) : (
            features.map((f, idx) => {
              const coords = Array.isArray(f.geometry.coordinates) ? (f.geometry.coordinates as [number, number]) : null;
              if (!coords || coords.length < 2) return null;
              const pos = clampMapPinPosition(coords[0], coords[1], INDIA_BBOX);
              const isCluster = Boolean(f.properties.cluster);
              return (
                <Pressable
                  key={`pin-${idx}`}
                  onPress={() =>
                    setSelectedEntry({
                      title: isCluster
                        ? `${String(f.properties.authorizedRecordCount)} Authorized Records`
                        : String(f.properties.title ?? 'Archive Record'),
                      subtitle: String(f.properties.locationName ?? 'Authorized Region'),
                      detail: String(f.properties.privacyNotice ?? `Precision: ${String(f.properties.locationPrecision ?? 'REGION')}`)
                    })
                  }
                  style={[
                    styles.pin,
                    isCluster && styles.clusterPin,
                    { left: `${pos.leftPct}%`, top: `${pos.topPct}%` }
                  ]}
                >
                  <Text style={styles.pinText}>
                    {isCluster ? String(f.properties.authorizedRecordCount) : String(f.properties.locationName ?? 'Pin')}
                  </Text>
                </Pressable>
              );
            })
          )}
        </View>
      )}

      {tab === 'TIMELINE' && (
        <View style={styles.listSection}>
          {timeline.length === 0 ? (
            <Text style={styles.emptyText}>No authorized timeline events for this selection.</Text>
          ) : (
            timeline.map((ev) => (
              <Pressable
                key={ev.eventId}
                style={styles.card}
                onPress={() =>
                  setSelectedEntry({
                    title: ev.title,
                    subtitle: `${ev.displayDate} • ${formatMobilePrecisionLabel(ev.datePrecision)}`,
                    detail: ev.uncertaintyExplanation ?? `Record: ${ev.recordTitle} (${ev.calendarSystem})`
                  })
                }
              >
                <Text style={styles.cardDate}>{ev.displayDate} • {formatMobilePrecisionLabel(ev.datePrecision)}</Text>
                <Text style={styles.cardTitle}>{ev.title}</Text>
                <Text style={styles.cardMeta}>{ev.recordTitle} • {ev.dateType}</Text>
              </Pressable>
            ))
          )}
        </View>
      )}

      {tab === 'LIST' && (
        <View style={styles.listSection}>
          {features.map((f, idx) => (
            <View key={`acc-${idx}`} style={styles.card}>
              <Text style={styles.cardTitle}>
                {f.properties.cluster
                  ? `Cluster (${String(f.properties.authorizedRecordCount)} records)`
                  : String(f.properties.title ?? 'Archive Record')}
              </Text>
              <Text style={styles.cardMeta}>
                {String(f.properties.locationName ?? '')} • {String(f.properties.locationPrecision ?? '')}
              </Text>
            </View>
          ))}
        </View>
      )}

      <Modal visible={Boolean(selectedEntry)} transparent animationType="slide" onRequestClose={() => setSelectedEntry(null)}>
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>{selectedEntry?.title}</Text>
            <Text style={styles.modalSub}>{selectedEntry?.subtitle}</Text>
            <Text style={styles.modalDetail}>{selectedEntry?.detail}</Text>
            <Pressable style={styles.closeBtn} onPress={() => setSelectedEntry(null)}>
              <Text style={styles.closeBtnText}>Close</Text>
            </Pressable>
          </View>
        </View>
      </Modal>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f8fafc' },
  content: { padding: 16 },
  heading: { fontSize: 20, fontWeight: '700', color: '#0f172a' },
  subheading: { fontSize: 12, color: '#475569', marginTop: 2, marginBottom: 12 },
  searchRow: { flexDirection: 'row', gap: 8, marginBottom: 10 },
  input: { flex: 1, backgroundColor: '#fff', borderWidth: 1, borderColor: '#cbd5e1', borderRadius: 8, paddingHorizontal: 10, paddingVertical: 8 },
  searchBtn: { backgroundColor: '#1d4ed8', paddingHorizontal: 14, justifyContent: 'center', borderRadius: 8 },
  searchBtnText: { color: '#fff', fontWeight: '600', fontSize: 13 },
  chipRow: { marginBottom: 10 },
  chip: { paddingHorizontal: 12, paddingVertical: 6, borderRadius: 16, backgroundColor: '#e2e8f0', marginRight: 8 },
  chipActive: { backgroundColor: '#0f766e' },
  chipText: { fontSize: 12, color: '#1e293b' },
  chipTextActive: { color: '#fff', fontWeight: '600' },
  tabRow: { flexDirection: 'row', gap: 8, marginBottom: 12 },
  tabBtn: { flex: 1, paddingVertical: 8, borderRadius: 8, backgroundColor: '#fff', borderWidth: 1, borderColor: '#cbd5e1', alignItems: 'center' },
  tabBtnActive: { backgroundColor: '#1e40af', borderColor: '#1e40af' },
  tabText: { fontSize: 12, color: '#334155', fontWeight: '600' },
  tabTextActive: { color: '#fff' },
  mapCanvas: { height: 280, backgroundColor: '#ecfeff', borderRadius: 12, borderWidth: 1, borderColor: '#bae6fd', position: 'relative', overflow: 'hidden', justifyContent: 'center', alignItems: 'center' },
  pin: { position: 'absolute', backgroundColor: '#1d4ed8', paddingHorizontal: 8, paddingVertical: 4, borderRadius: 12, borderWidth: 1, borderColor: '#fff' },
  clusterPin: { backgroundColor: '#4338ca' },
  pinText: { color: '#fff', fontSize: 11, fontWeight: '600' },
  listSection: { gap: 8 },
  card: { backgroundColor: '#fff', borderRadius: 8, padding: 12, borderWidth: 1, borderColor: '#e2e8f0' },
  cardDate: { fontSize: 11, color: '#1d4ed8', fontWeight: '600' },
  cardTitle: { fontSize: 14, fontWeight: '600', color: '#0f172a', marginTop: 2 },
  cardMeta: { fontSize: 12, color: '#64748b', marginTop: 2 },
  emptyText: { fontSize: 13, color: '#64748b', textAlign: 'center', padding: 16 },
  errorText: { fontSize: 13, color: '#b91c1c', marginBottom: 8 },
  modalBackdrop: { flex: 1, backgroundColor: 'rgba(0,0,0,0.4)', justifyContent: 'flex-end' },
  modalCard: { backgroundColor: '#fff', borderTopLeftRadius: 16, borderTopRightRadius: 16, padding: 20 },
  modalTitle: { fontSize: 17, fontWeight: '700', color: '#0f172a' },
  modalSub: { fontSize: 13, color: '#1d4ed8', marginTop: 4 },
  modalDetail: { fontSize: 13, color: '#334155', marginTop: 8, marginBottom: 16 },
  closeBtn: { backgroundColor: '#0f172a', paddingVertical: 10, borderRadius: 8, alignItems: 'center' },
  closeBtnText: { color: '#fff', fontWeight: '600' }
});
