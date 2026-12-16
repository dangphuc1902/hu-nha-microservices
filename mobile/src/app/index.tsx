import { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import * as api from '../lib/api';
import { useAuth } from '../lib/auth';
import { colors, formatVnd } from '../lib/theme';

type HomeData = {
  total: number;
  wallets: api.Wallet[];
  dashboard: api.Dashboard;
  transactions: api.Transaction[];
};

export default function HomeScreen() {
  const { user, signOut } = useAuth();
  const [data, setData] = useState<HomeData | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      const [total, wallets, dashboard, transactions] = await Promise.all([
        api.getTotalBalance(),
        api.getWallets(),
        api.getDashboard(),
        api.getRecentTransactions(5),
      ]);
      setData({ total, wallets, dashboard, transactions });
      setError(null);
    } catch (e: any) {
      setError(e?.message ?? 'Không tải được dữ liệu');
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const onRefresh = async () => {
    setRefreshing(true);
    await load();
    setRefreshing(false);
  };

  const month = new Date().getMonth() + 1;
  const summary = data?.dashboard.summary;

  return (
    <SafeAreaView style={styles.safe} edges={['top']}>
      <View style={styles.header}>
        <View>
          <Text style={styles.appName}>Hũ Nhà</Text>
          <Text style={styles.hello}>Xin chào, {user?.username}</Text>
        </View>
        <Pressable onPress={signOut} hitSlop={8} accessibilityRole="button">
          <Text style={styles.logout}>Đăng xuất</Text>
        </Pressable>
      </View>

      <ScrollView
        contentContainerStyle={styles.content}
        refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
      >
        {error && (
          <View style={[styles.card, styles.errorCard]}>
            <Text style={styles.errorText}>{error}</Text>
            <Text style={styles.muted}>Kéo xuống để thử lại.</Text>
          </View>
        )}

        {!data && !error ? (
          <ActivityIndicator style={{ marginTop: 48 }} color={colors.primary} />
        ) : data ? (
          <>
            <View style={styles.card}>
              <Text style={styles.muted}>Tổng số dư</Text>
              <Text style={[styles.total, data.total < 0 && { color: colors.error }]}>{formatVnd(data.total)}</Text>
              <View style={styles.divider} />
              <Text style={styles.muted}>Tháng {month}</Text>
              <View style={styles.row}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.muted}>Thu</Text>
                  <Text style={[styles.figure, { color: colors.income }]}>+{formatVnd(summary?.totalIncome ?? 0)}</Text>
                </View>
                <View style={{ flex: 1 }}>
                  <Text style={styles.muted}>Chi</Text>
                  <Text style={[styles.figure, { color: colors.expense }]}>−{formatVnd(summary?.totalExpense ?? 0)}</Text>
                </View>
              </View>
            </View>

            <Text style={styles.section}>Ví của bạn</Text>
            {data.wallets.length === 0 ? (
              <View style={styles.card}>
                <Text style={styles.muted}>Chưa có ví nào.</Text>
              </View>
            ) : (
              <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 12 }}>
                {data.wallets.map((w) => (
                  <View key={w.id} style={[styles.card, styles.wallet]}>
                    <Text style={styles.walletName} numberOfLines={1}>{w.name}</Text>
                    <Text style={styles.figure}>{formatVnd(w.balance)}</Text>
                  </View>
                ))}
              </ScrollView>
            )}

            <Text style={styles.section}>Giao dịch gần đây</Text>
            <View style={styles.card}>
              {data.transactions.length === 0 ? (
                <Text style={styles.muted}>Chưa có giao dịch.</Text>
              ) : (
                data.transactions.map((t, i) => (
                  <View key={t.id} style={[styles.txRow, i > 0 && styles.txBorder]}>
                    <View style={{ flex: 1, marginRight: 12 }}>
                      <Text style={styles.txTitle} numberOfLines={1}>
                        {t.categoryName ?? t.note ?? t.description ?? 'Giao dịch'}
                      </Text>
                      <Text style={styles.muted} numberOfLines={1}>
                        {formatDate(t.transactionDate)}
                        {t.walletName ? ` · ${t.walletName}` : ''}
                      </Text>
                    </View>
                    <Text
                      style={[
                        styles.figure,
                        t.type !== 'TRANSFER' && { color: t.type === 'INCOME' ? colors.income : colors.expense },
                      ]}
                    >
                      {t.type === 'INCOME' ? '+' : t.type === 'EXPENSE' ? '−' : '⇄ '}
                      {formatVnd(t.amount)}
                    </Text>
                  </View>
                ))
              )}
            </View>
          </>
        ) : null}
      </ScrollView>
    </SafeAreaView>
  );
}

function formatDate(iso: string) {
  const d = new Date(iso);
  return isNaN(d.getTime()) ? '' : d.toLocaleDateString('vi-VN');
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: colors.bg },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 16,
    paddingVertical: 12,
  },
  appName: { fontSize: 22, fontWeight: '700', color: colors.text },
  hello: { fontSize: 14, color: colors.muted, marginTop: 2 },
  logout: { color: colors.primary, fontSize: 15, fontWeight: '600' },
  content: { padding: 16, paddingBottom: 32 },
  card: {
    backgroundColor: colors.surface,
    borderRadius: 14,
    padding: 16,
    borderWidth: 1,
    borderColor: colors.border,
  },
  errorCard: { borderColor: colors.error, marginBottom: 16 },
  errorText: { color: colors.error, fontWeight: '600', marginBottom: 4 },
  muted: { fontSize: 13, color: colors.muted },
  total: { fontSize: 30, fontWeight: '700', color: colors.text, marginTop: 4 },
  divider: { height: 1, backgroundColor: colors.border, marginVertical: 14 },
  row: { flexDirection: 'row', marginTop: 8 },
  figure: { fontSize: 16, fontWeight: '600', color: colors.text, marginTop: 2, fontVariant: ['tabular-nums'] },
  section: { fontSize: 17, fontWeight: '600', color: colors.text, marginTop: 24, marginBottom: 10 },
  wallet: { width: 170 },
  walletName: { fontSize: 14, color: colors.muted, marginBottom: 6 },
  txRow: { flexDirection: 'row', alignItems: 'center', paddingVertical: 10 },
  txBorder: { borderTopWidth: 1, borderTopColor: colors.border },
  txTitle: { fontSize: 15, color: colors.text, marginBottom: 2 },
});
