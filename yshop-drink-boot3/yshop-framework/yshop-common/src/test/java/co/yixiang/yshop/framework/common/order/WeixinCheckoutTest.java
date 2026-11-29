package co.yixiang.yshop.framework.common.order;

import co.yixiang.yshop.framework.common.exception.ServiceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeixinCheckoutTest {

    private static final String NOTICE = "4200000000000000000000000001";

    @AfterEach
    void gateStaysClosed() {
        WeixinPayGate.clear();
        WeixinPayGate.clearCallback();
    }

    @Test
    void notConfiguredDoesNotConnectOrPreorderOrSettle() {
        Harness harness = harness(false);
        ServiceException missing = assertThrows(ServiceException.class,
                () -> harness.checkout.preorder(order("routine", "openid-fixture")));
        assertEquals(WeixinPayGate.MISSING_ACCESS, missing.getMessage());
        assertEquals(0, harness.client.calls.get());
        assertEquals(0, harness.intents.rows.size());
        assertEquals(0, harness.settled.get());
        assertFalse(PayChannels.settles("weixin"));
        assertFalse(PayChannels.settles("alipay"));

        assertFalse(harness.checkout.accept(WeixinPayGate.DETAILS_MINIAPP,
                new WeixinCheckout.Notice(true, true, "W1", NOTICE, 100)));
        assertEquals(0, harness.settled.get());
        assertFalse(PayChannels.settles("weixin"));
    }

    @Test
    void missingJsapiOpenidFailsClosedWithoutPreorder() {
        Harness harness = harness(true);
        ServiceException missing = assertThrows(ServiceException.class,
                () -> harness.checkout.preorder(order("routine", "  ")));
        assertEquals(WeixinPayGate.OPENID_MISSING, missing.getMessage());
        assertEquals(0, harness.client.calls.get());
        assertTrue(harness.intents.rows.isEmpty());
        assertEquals(0, harness.settled.get());
    }

    @Test
    void signatureFailureAnswersFailAndDoesNotSettle() {
        Harness harness = harness(true);
        Map<String, Object> prepaid = harness.checkout.preorder(order("routine", "openid-fixture"));
        assertEquals("JSAPI", prepaid.get("trade_type"));
        assertEquals(0, harness.settled.get());
        String outTradeNo = harness.client.lastOutTradeNo;

        assertFalse(harness.checkout.accept(WeixinPayGate.DETAILS_MINIAPP,
                new WeixinCheckout.Notice(false, true, outTradeNo, NOTICE, 1280)));
        assertEquals(0, harness.settled.get());
        assertEquals(WeixinCheckout.Intent.PREORDERED, harness.intents.rows.get(outTradeNo).status);
        assertFalse(PayChannels.settles("weixin"));
    }

    @Test
    void amountMismatchAnswersFailAndDoesNotSettle() {
        Harness harness = harness(true);
        harness.checkout.preorder(hotpot(1L, "h5"));
        harness.checkout.preorder(hotpot(2L, "h5"));
        assertEquals(WeixinPayGate.DETAILS_H5, harness.client.lastDetailsId);
        assertNull(harness.client.lastOpenid);
        String first = "W100000000000000001";
        String second = "W100000000000000002";
        assertEquals(first, harness.intents.rows.get(first).outTradeNo);
        assertEquals(2L, harness.intents.rows.get(second).shopId);
        assertEquals(WeixinPayGate.DETAILS_H5, harness.intents.rows.get(first).detailsId);
        assertEquals(WeixinPayGate.DETAILS_H5, harness.intents.rows.get(second).detailsId);

        assertFalse(harness.checkout.accept(WeixinPayGate.DETAILS_H5,
                new WeixinCheckout.Notice(true, true, first, NOTICE, 1279)));
        assertEquals(0, harness.settled.get());
        assertEquals(WeixinCheckout.Intent.PREORDERED, harness.intents.rows.get(first).status);
        assertFalse(PayChannels.settles("weixin"));
    }

    @Test
    void replayOfReconciledIntentAnswersSuccessOnce() {
        Harness harness = harness(true);
        Map<String, Object> prepaid = harness.checkout.preorder(order("wechat", "openid-fixture"));
        assertEquals("W-JSAPI", prepaid.get("trade_type"));
        String outTradeNo = harness.client.lastOutTradeNo;
        WeixinCheckout.Notice notice = new WeixinCheckout.Notice(true, true, outTradeNo, NOTICE, 1280);

        assertTrue(harness.checkout.accept(WeixinPayGate.DETAILS_WECHAT, notice));
        assertEquals(1, harness.settled.get());
        assertEquals(WeixinCheckout.TARGET_ORDER, harness.lastTargetType);
        assertEquals("S1", harness.lastTargetId);
        assertEquals(1280, harness.lastAmount);
        assertEquals(NOTICE, harness.lastNotifyKey);
        assertTrue(harness.sawConnectedDuringSettle);
        assertEquals(WeixinCheckout.Intent.RECONCILED, harness.intents.rows.get(outTradeNo).status);
        assertFalse(PayChannels.settles("weixin"));

        assertTrue(harness.checkout.accept(WeixinPayGate.DETAILS_WECHAT, notice));
        assertEquals(1, harness.settled.get());
        assertEquals(NOTICE, harness.intents.rows.get(outTradeNo).transactionId);

        assertFalse(harness.checkout.accept(WeixinPayGate.DETAILS_WECHAT,
                new WeixinCheckout.Notice(true, true, outTradeNo, "4200000000000000000000000002", 1280)));
        assertEquals(1, harness.settled.get());
    }

    @Test
    void settlementRefusalDoesNotMarkTheIntentReconciled() {
        Harness harness = harness(true);
        harness.settle = false;
        harness.checkout.preorder(order("routine", "openid-fixture"));
        String outTradeNo = harness.client.lastOutTradeNo;
        assertFalse(harness.checkout.accept(WeixinPayGate.DETAILS_MINIAPP,
                new WeixinCheckout.Notice(true, true, outTradeNo, NOTICE, 1280)));
        assertEquals(WeixinCheckout.Intent.PREORDERED, harness.intents.rows.get(outTradeNo).status);
        assertEquals(1, harness.settled.get());
        assertFalse(PayChannels.settles("weixin"));
    }

    private static WeixinCheckout.Request order(String from, String openid) {
        return new WeixinCheckout.Request(9L, 1L, WeixinCheckout.TARGET_ORDER, "S1", 1280, from, "商品购买", openid);
    }

    private static WeixinCheckout.Request hotpot(long shopId, String from) {
        return new WeixinCheckout.Request(9L, shopId, WeixinCheckout.TARGET_HOTPOT, "88", 8800, from, "火锅结账", null);
    }

    private static Harness harness(boolean connected) {
        Harness harness = new Harness();
        harness.presence.connected = connected;
        harness.checkout = new WeixinCheckout(harness.presence, harness.intents, harness.client,
                (targetType, targetId, amountFen, notifyKey) -> {
                    harness.sawConnectedDuringSettle = PayChannels.settles("weixin");
                    harness.lastTargetType = targetType;
                    harness.lastTargetId = targetId;
                    harness.lastAmount = amountFen;
                    harness.lastNotifyKey = notifyKey;
                    harness.settled.incrementAndGet();
                    return harness.settle;
                }, harness.numbers);
        return harness;
    }

    private static final class Harness {
        private final Presence presence = new Presence();
        private final MemIntents intents = new MemIntents();
        private final FakeClient client = new FakeClient();
        private final AtomicInteger settled = new AtomicInteger();
        private final OutTradeNos numbers = new OutTradeNos();
        private WeixinCheckout checkout;
        private boolean settle = true;
        private boolean sawConnectedDuringSettle;
        private String lastTargetType;
        private String lastTargetId;
        private int lastAmount;
        private String lastNotifyKey;
    }

    private static final class Presence implements WeixinCheckout.PresenceSource {
        private boolean connected;

        @Override
        public WeixinPayGate.Presence load(String detailsId) {
            if (!connected) {
                return new WeixinPayGate.Presence(false, false, false, false);
            }
            return new WeixinPayGate.Presence(true, true, true, true);
        }
    }

    private static final class MemIntents implements WeixinCheckout.IntentStore {
        private final Map<String, WeixinCheckout.Intent> rows = new HashMap<>();

        @Override
        public void insert(WeixinCheckout.Intent intent) {
            if (rows.containsKey(intent.outTradeNo)) {
                throw new IllegalStateException("duplicate");
            }
            rows.put(intent.outTradeNo, intent);
        }

        @Override
        public WeixinCheckout.Intent find(String outTradeNo) {
            return rows.get(outTradeNo);
        }

        @Override
        public boolean markReconciled(String outTradeNo, String transactionId) {
            WeixinCheckout.Intent intent = rows.get(outTradeNo);
            if (intent == null || !WeixinCheckout.Intent.PREORDERED.equals(intent.status)) {
                return false;
            }
            intent.status = WeixinCheckout.Intent.RECONCILED;
            intent.transactionId = transactionId;
            return true;
        }
    }

    private static final class FakeClient implements WeixinCheckout.PreorderClient {
        private final AtomicInteger calls = new AtomicInteger();
        private String lastOutTradeNo;
        private String lastDetailsId;
        private String lastOpenid;

        @Override
        public Object preorder(String detailsId, String wayTrade, String subject, int amountFen, String outTradeNo,
                               String openid) {
            calls.incrementAndGet();
            lastOutTradeNo = outTradeNo;
            lastDetailsId = detailsId;
            lastOpenid = openid;
            if ("MWEB".equals(wayTrade)) {
                return "https://fixture.example/mweb";
            }
            Map<String, String> data = new HashMap<>();
            data.put("timeStamp", "1");
            data.put("nonceStr", "fixture");
            data.put("package", "prepay_id=fixture");
            data.put("paySign", "fixture");
            return data;
        }
    }

    private static final class OutTradeNos implements WeixinCheckout.OutTradeNos {
        private int seq;

        @Override
        public String next() {
            seq++;
            return "W10000000000000000" + seq;
        }
    }

}
