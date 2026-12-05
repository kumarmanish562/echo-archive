import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  KeyboardAvoidingView,
  Platform,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';
import { aiMobileService } from '../services/aiMobileService';
import type { FeedbackRating, MobileCitation } from '../types/ai';
import { describeMobileAnswerStatus, extractCitationNavParams } from '../utils/aiMobilePolicy';

const LANGUAGES = [
  { code: 'en', label: 'EN' },
  { code: 'hi', label: 'HI' },
  { code: 'hne', label: 'HNE' },
  { code: 'ta', label: 'TA' },
];

interface ChatTurn {
  id: string;
  role: 'USER' | 'ASSISTANT';
  text: string;
  statusLabel?: string;
  translatedAnswer?: boolean;
  citations?: MobileCitation[];
  limitations?: string[];
}

export function AiChatScreen({ route, navigation }: { route: any; navigation: any }) {
  const [conversationId, setConversationId] = useState<string | null>(route?.params?.conversationId || null);
  const [turns, setTurns] = useState<ChatTurn[]>([]);
  const [question, setQuestion] = useState('');
  const [language, setLanguage] = useState('en');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [feedbackMap, setFeedbackMap] = useState<Record<string, FeedbackRating>>({});

  useEffect(() => {
    if (!conversationId) return;
    async function loadHistory() {
      setLoading(true);
      try {
        const msgs = await aiMobileService.getMessages(conversationId!);
        const list: ChatTurn[] = [];
        for (const m of msgs) {
          if (m.role === 'ASSISTANT') {
            try {
              const detail = await aiMobileService.getMessageDetail(m.id);
              list.push({
                id: detail.messageId,
                role: 'ASSISTANT',
                text: detail.answer,
                statusLabel: describeMobileAnswerStatus(detail.answerStatus),
                translatedAnswer: detail.translatedAnswer,
                citations: detail.citations,
                limitations: detail.limitations,
              });
              continue;
            } catch {
              // fallback
            }
          }
          list.push({
            id: m.id,
            role: m.role,
            text: m.content,
            statusLabel: m.role === 'ASSISTANT' ? describeMobileAnswerStatus(m.answerStatus) : undefined,
            translatedAnswer: m.translatedAnswer,
            limitations: m.limitations,
          });
        }
        setTurns(list);
      } catch (err: unknown) {
        setError(err instanceof Error ? err.message : 'Unable to load messages');
      } finally {
        setLoading(false);
      }
    }
    void loadHistory();
  }, [conversationId]);

  async function handleAsk() {
    const q = question.trim();
    if (!q || loading) return;
    setLoading(true);
    setError(null);
    try {
      const answer = await aiMobileService.askQuestion({
        question: q,
        conversationId,
        responseLanguage: language,
      });
      setConversationId(answer.conversationId);
      setQuestion('');
      setTurns((prev) => [
        ...prev,
        { id: answer.questionMessageId || `u-${Date.now()}`, role: 'USER', text: q },
        {
          id: answer.messageId,
          role: 'ASSISTANT',
          text: answer.answer,
          statusLabel: describeMobileAnswerStatus(answer.answerStatus),
          translatedAnswer: answer.translatedAnswer,
          citations: answer.citations,
          limitations: answer.limitations,
        },
      ]);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Network error: AI requires live server connection');
    } finally {
      setLoading(false);
    }
  }

  async function openCitationSource(cit: MobileCitation) {
    try {
      // Recheck live permission before opening source
      const verifiedCit = await aiMobileService.resolveAuthorizedCitation(cit.id);
      navigation.navigate('SourceDetail', extractCitationNavParams(verifiedCit));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Source permission check failed');
    }
  }

  async function sendFeedback(messageId: string, rating: FeedbackRating) {
    try {
      await aiMobileService.submitFeedback(messageId, rating);
      setFeedbackMap((prev) => ({ ...prev, [messageId]: rating }));
    } catch {
      setError('Failed submitting feedback');
    }
  }

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
    >
      <View style={styles.langRow}>
        {LANGUAGES.map((l) => (
          <TouchableOpacity
            key={l.code}
            style={[styles.chip, language === l.code && styles.chipActive]}
            onPress={() => setLanguage(l.code)}
          >
            <Text style={[styles.chipText, language === l.code && styles.chipTextActive]}>{l.label}</Text>
          </TouchableOpacity>
        ))}
      </View>

      {error && (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>{error}</Text>
          <TouchableOpacity onPress={() => void handleAsk()}>
            <Text style={styles.retryText}>Retry</Text>
          </TouchableOpacity>
        </View>
      )}

      <FlatList
        data={turns}
        keyExtractor={(item) => item.id}
        style={styles.list}
        ListEmptyComponent={
          <Text style={styles.emptyText}>Ask a question below to retrieve cited cultural heritage records.</Text>
        }
        renderItem={({ item }) => (
          <View style={[styles.bubble, item.role === 'USER' ? styles.userBubble : styles.assistantBubble]}>
            {item.role === 'ASSISTANT' && (
              <View style={styles.badgeRow}>
                {item.statusLabel && <Text style={styles.badge}>{item.statusLabel}</Text>}
                {item.translatedAnswer && <Text style={styles.translatedBadge}>AI Translated Notice</Text>}
              </View>
            )}

            <Text style={item.role === 'USER' ? styles.userText : styles.assistantText}>{item.text}</Text>

            {item.limitations && item.limitations.length > 0 && (
              <Text style={styles.limitationText}>Note: {item.limitations.join(' ')}</Text>
            )}

            {item.citations && item.citations.length > 0 && (
              <View style={styles.citationList}>
                {item.citations.map((cit) => (
                  <TouchableOpacity
                    key={cit.id}
                    style={styles.citationCard}
                    onPress={() => void openCitationSource(cit)}
                  >
                    <Text style={styles.citationTitle}>[{cit.citationId}] {cit.title}</Text>
                    <Text style={styles.citationMeta}>
                      {cit.sourceType} · {cit.languageCode.toUpperCase()} · Tap to verify & open source
                    </Text>
                  </TouchableOpacity>
                ))}
              </View>
            )}

            {item.role === 'ASSISTANT' && (
              <View style={styles.feedbackRow}>
                <TouchableOpacity onPress={() => void sendFeedback(item.id, 'HELPFUL')}>
                  <Text style={styles.feedbackBtn}>
                    {feedbackMap[item.id] === 'HELPFUL' ? 'Helpful ✓' : 'Helpful'}
                  </Text>
                </TouchableOpacity>
                <TouchableOpacity onPress={() => void sendFeedback(item.id, 'NOT_HELPFUL')}>
                  <Text style={styles.feedbackBtn}>
                    {feedbackMap[item.id] === 'NOT_HELPFUL' ? 'Not Helpful ✓' : 'Not Helpful'}
                  </Text>
                </TouchableOpacity>
              </View>
            )}
          </View>
        )}
      />

      {loading && <ActivityIndicator size="small" color="#2563EB" style={{ marginVertical: 6 }} />}

      <View style={styles.inputRow}>
        <TextInput
          style={styles.input}
          value={question}
          onChangeText={setQuestion}
          placeholder="Ask about cultural traditions, archives..."
          onSubmitEditing={() => void handleAsk()}
        />
        <TouchableOpacity style={styles.sendBtn} onPress={() => void handleAsk()}>
          <Text style={styles.sendBtnText}>Send</Text>
        </TouchableOpacity>
      </View>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 12 },
  langRow: { flexDirection: 'row', gap: 8, marginBottom: 8 },
  chip: { paddingHorizontal: 10, paddingVertical: 5, borderRadius: 14, backgroundColor: '#E5E7EB' },
  chipActive: { backgroundColor: '#2563EB' },
  chipText: { fontSize: 12, color: '#374151', fontWeight: '600' },
  chipTextActive: { color: '#FFFFFF' },
  list: { flex: 1 },
  emptyText: { textAlign: 'center', color: '#6B7280', marginTop: 36, fontSize: 13 },
  bubble: { padding: 12, borderRadius: 10, marginBottom: 10 },
  userBubble: { backgroundColor: '#2563EB', marginLeft: 40 },
  assistantBubble: { backgroundColor: '#FFFFFF', marginRight: 20, borderWidth: 1, borderColor: '#E5E7EB' },
  userText: { color: '#FFFFFF', fontSize: 14 },
  assistantText: { color: '#111827', fontSize: 14, lineHeight: 20 },
  badgeRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 6, marginBottom: 6 },
  badge: { fontSize: 11, color: '#047857', backgroundColor: '#ECFDF5', paddingHorizontal: 8, paddingVertical: 2, borderRadius: 6, fontWeight: '600' },
  translatedBadge: { fontSize: 11, color: '#6D28D9', backgroundColor: '#F5F3FF', paddingHorizontal: 8, paddingVertical: 2, borderRadius: 6 },
  limitationText: { marginTop: 8, fontSize: 12, color: '#92400E', backgroundColor: '#FEF3C7', padding: 8, borderRadius: 6 },
  citationList: { marginTop: 8, gap: 6 },
  citationCard: { backgroundColor: '#F3F4F6', padding: 8, borderRadius: 6 },
  citationTitle: { fontSize: 12, fontWeight: '700', color: '#1D4ED8' },
  citationMeta: { fontSize: 11, color: '#4B5563', marginTop: 2 },
  feedbackRow: { flexDirection: 'row', gap: 16, marginTop: 8, borderTopWidth: 1, borderTopColor: '#F3F4F6', paddingTop: 6 },
  feedbackBtn: { fontSize: 12, color: '#4B5563', fontWeight: '600' },
  errorBox: { backgroundColor: '#FEE2E2', padding: 10, borderRadius: 8, marginBottom: 8, flexDirection: 'row', justifyContent: 'space-between' },
  errorText: { color: '#991B1B', fontSize: 12, flex: 1 },
  retryText: { color: '#1D4ED8', fontWeight: '700', fontSize: 12, marginLeft: 8 },
  inputRow: { flexDirection: 'row', gap: 8, paddingTop: 8 },
  input: { flex: 1, backgroundColor: '#FFFFFF', borderWidth: 1, borderColor: '#D1D5DB', borderRadius: 8, paddingHorizontal: 12, paddingVertical: 10 },
  sendBtn: { backgroundColor: '#2563EB', borderRadius: 8, paddingHorizontal: 16, justifyContent: 'center' },
  sendBtnText: { color: '#FFFFFF', fontWeight: '600' },
});

export default AiChatScreen;
