import React, { useEffect, useState } from 'react';
import {
  FlatList,
  KeyboardAvoidingView,
  Platform,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';
import { communityMobileService } from '../services/communityMobileService';
import type { MobileComment, MobileDiscussion } from '../types/community';

export function DiscussionDetailScreen({ route }: { route: any }) {
  const discussion: MobileDiscussion = route.params.discussion;
  const [comments, setComments] = useState<MobileComment[]>([]);
  const [replyText, setReplyText] = useState('');
  const [error, setError] = useState<string | null>(null);

  async function loadComments() {
    try {
      setComments(await communityMobileService.listComments(discussion.id));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to load replies');
    }
  }

  useEffect(() => {
    void loadComments();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [discussion.id]);

  async function handleReply() {
    if (!replyText.trim()) return;
    setError(null);
    try {
      await communityMobileService.addComment(discussion.id, replyText.trim());
      setReplyText('');
      await loadComments();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to send reply');
    }
  }

  return (
    <KeyboardAvoidingView style={styles.container} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <View style={styles.header}>
        <Text style={styles.title}>{discussion.title}</Text>
        <Text style={styles.body}>{discussion.description}</Text>
      </View>

      {error && <Text style={styles.error}>{error}</Text>}

      <FlatList
        data={comments}
        keyExtractor={(item) => item.id}
        renderItem={({ item }) => (
          <View style={[styles.commentCard, { marginLeft: Math.min(3, item.depth) * 14 }]}>
            <Text style={styles.commentBody}>{item.content}</Text>
            <Text style={styles.commentMeta}>{item.status}</Text>
          </View>
        )}
      />

      <View style={styles.inputRow}>
        <TextInput
          style={styles.input}
          value={replyText}
          onChangeText={setReplyText}
          placeholder="Add a comment or reply..."
        />
        <TouchableOpacity style={styles.sendBtn} onPress={() => void handleReply()}>
          <Text style={styles.sendBtnText}>Post</Text>
        </TouchableOpacity>
      </View>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F9FAFB', padding: 14 },
  header: { backgroundColor: '#FFFFFF', padding: 14, borderRadius: 8, borderWidth: 1, borderColor: '#E5E7EB', marginBottom: 10 },
  title: { fontSize: 17, fontWeight: '700', color: '#111827' },
  body: { fontSize: 13, color: '#374151', marginTop: 6 },
  commentCard: { backgroundColor: '#FFFFFF', padding: 10, borderRadius: 8, marginBottom: 8, borderWidth: 1, borderColor: '#E5E7EB' },
  commentBody: { fontSize: 13, color: '#1F2937' },
  commentMeta: { fontSize: 11, color: '#6B7280', marginTop: 4 },
  error: { color: '#991B1B', fontSize: 12, marginBottom: 8 },
  inputRow: { flexDirection: 'row', gap: 8, paddingTop: 8 },
  input: { flex: 1, backgroundColor: '#FFFFFF', borderWidth: 1, borderColor: '#D1D5DB', borderRadius: 8, paddingHorizontal: 12, paddingVertical: 10 },
  sendBtn: { backgroundColor: '#2563EB', borderRadius: 8, paddingHorizontal: 16, justifyContent: 'center' },
  sendBtnText: { color: '#FFFFFF', fontWeight: '600' },
});

export default DiscussionDetailScreen;
