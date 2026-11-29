package co.yixiang.yshop.framework.common.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

import static co.yixiang.yshop.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static co.yixiang.yshop.framework.common.exception.util.ServiceExceptionUtil.exception;
import static co.yixiang.yshop.framework.common.exception.util.ServiceExceptionUtil.exception0;

/**
 * 同一个微信网关。顾客订单和火锅账单都是这张支付意向的对账对象，不是两套预下单。
 * out_trade_no 只由支付意向分配。预下单不把订单或台次标成已付，也不释放桌台。
 * 通知只有在签名有效、金额与意向一致、并且对账成功或是一次已对账意向的重放时，才回答成功。
 */
public final class WeixinCheckout {

    public static final String TARGET_ORDER = "ORDER";

    public static final String TARGET_HOTPOT = "HOTPOT";

    private final PresenceSource presence;

    private final IntentStore intents;

    private final PreorderClient client;

    private final Settlements settlements;

    private final OutTradeNos numbers;

    public WeixinCheckout(PresenceSource presence, IntentStore intents, PreorderClient client,
                          Settlements settlements, OutTradeNos numbers) {
        this.presence = presence;
        this.intents = intents;
        this.client = client;
        this.settlements = settlements;
        this.numbers = numbers;
    }

    public Map<String, Object> preorder(Request request) {
        if (request == null || request.amountFen <= 0 || blank(request.targetType) || blank(request.targetId)
                || request.shopId <= 0) {
            throw exception(BAD_REQUEST);
        }
        String detailsId = WeixinPayGate.detailsIdOf(request.from);
        if (detailsId == null || WeixinPayGate.wayTrade(detailsId) == null) {
            throw exception0(BAD_REQUEST.getCode(), WeixinPayGate.MISSING_ACCESS);
        }
        WeixinPayGate.Presence configured = presence.load(detailsId);
        if (configured == null || !configured.connected()) {
            throw exception0(BAD_REQUEST.getCode(), WeixinPayGate.MISSING_ACCESS);
        }
        if (WeixinPayGate.jsapi(detailsId) && blank(request.openid)) {
            throw exception0(BAD_REQUEST.getCode(), WeixinPayGate.OPENID_MISSING);
        }
        String outTradeNo = numbers.next();
        Intent intent = new Intent(outTradeNo, request.targetType, request.targetId.trim(), request.shopId,
                request.amountFen, "weixin", detailsId, WeixinPayGate.tradeType(detailsId), Intent.PREORDERED, null);
        intents.insert(intent);
        Object data;
        try {
            data = client.preorder(detailsId, WeixinPayGate.wayTrade(detailsId), request.subject, request.amountFen,
                    outTradeNo, WeixinPayGate.jsapi(detailsId) ? request.openid : null);
        } catch (RuntimeException ex) {
            throw exception0(BAD_REQUEST.getCode(), WeixinPayGate.MISSING_ACCESS);
        }
        if (data == null) {
            throw exception0(BAD_REQUEST.getCode(), WeixinPayGate.MISSING_ACCESS);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("trade_type", intent.tradeType);
        map.put("data", data);
        return map;
    }

    /**
     * @return true 时才可以向微信回答成功
     */
    public boolean accept(String callbackDetailsId, Notice notice) {
        if (notice == null || !notice.signatureValid || !notice.resultSuccess || blank(notice.outTradeNo)
                || blank(notice.transactionId) || blank(callbackDetailsId)) {
            return false;
        }
        Intent intent = intents.find(notice.outTradeNo.trim());
        if (intent == null || !callbackDetailsId.equals(intent.detailsId)) {
            return false;
        }
        WeixinPayGate.Presence configured = presence.load(intent.detailsId);
        if (configured == null || !configured.connected()) {
            return false;
        }
        if (notice.amountFen != intent.amountFen || intent.amountFen <= 0) {
            return false;
        }
        if (Intent.RECONCILED.equals(intent.status)) {
            return notice.transactionId.equals(intent.transactionId);
        }
        if (!Intent.PREORDERED.equals(intent.status)) {
            return false;
        }
        WeixinPayGate.bind(true);
        try {
            boolean settled = settlements.reconcile(intent.targetType, intent.targetId, intent.amountFen,
                    notice.transactionId.trim());
            if (!settled) {
                return false;
            }
            if (intents.markReconciled(intent.outTradeNo, notice.transactionId.trim())) {
                return true;
            }
            Intent again = intents.find(intent.outTradeNo);
            return again != null && Intent.RECONCILED.equals(again.status)
                    && notice.transactionId.trim().equals(again.transactionId);
        } catch (RuntimeException ex) {
            return false;
        } finally {
            WeixinPayGate.clear();
        }
    }

    public static int yuanToFen(BigDecimal yuan) {
        if (yuan == null) {
            throw exception(BAD_REQUEST);
        }
        BigDecimal fen = yuan.movePointRight(2).setScale(0, RoundingMode.HALF_UP);
        if (fen.signum() <= 0 || fen.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            throw exception(BAD_REQUEST);
        }
        return fen.intValue();
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public interface PresenceSource {
        WeixinPayGate.Presence load(String detailsId);
    }

    public interface IntentStore {
        void insert(Intent intent);

        Intent find(String outTradeNo);

        /**
         * @return 这一次是否从预下单改成了已对账
         */
        boolean markReconciled(String outTradeNo, String transactionId);
    }

    public interface PreorderClient {
        Object preorder(String detailsId, String wayTrade, String subject, int amountFen, String outTradeNo,
                        String openid);
    }

    public interface Settlements {
        /**
         * 订单侧只能交给支付对账入账。火锅侧只能在金额仍等于应付时标已付并释放桌台。
         */
        boolean reconcile(String targetType, String targetId, int amountFen, String notifyKey);
    }

    public interface OutTradeNos {
        String next();
    }

    public static final class Request {
        public final long uid;
        public final long shopId;
        public final String targetType;
        public final String targetId;
        public final int amountFen;
        public final String from;
        public final String subject;
        public final String openid;

        public Request(long uid, long shopId, String targetType, String targetId, int amountFen, String from,
                       String subject, String openid) {
            this.uid = uid;
            this.shopId = shopId;
            this.targetType = targetType;
            this.targetId = targetId;
            this.amountFen = amountFen;
            this.from = from;
            this.subject = subject;
            this.openid = openid;
        }
    }

    public static final class Notice {
        public final boolean signatureValid;
        public final boolean resultSuccess;
        public final String outTradeNo;
        public final String transactionId;
        public final int amountFen;

        public Notice(boolean signatureValid, boolean resultSuccess, String outTradeNo, String transactionId,
                      int amountFen) {
            this.signatureValid = signatureValid;
            this.resultSuccess = resultSuccess;
            this.outTradeNo = outTradeNo;
            this.transactionId = transactionId;
            this.amountFen = amountFen;
        }
    }

    public static final class Intent {
        public static final String PREORDERED = "PREORDERED";
        public static final String RECONCILED = "RECONCILED";

        public final String outTradeNo;
        public final String targetType;
        public final String targetId;
        public final long shopId;
        public final int amountFen;
        public final String payType;
        public final String detailsId;
        public final String tradeType;
        public String status;
        public String transactionId;

        public Intent(String outTradeNo, String targetType, String targetId, long shopId, int amountFen,
                      String payType, String detailsId, String tradeType, String status, String transactionId) {
            this.outTradeNo = outTradeNo;
            this.targetType = targetType;
            this.targetId = targetId;
            this.shopId = shopId;
            this.amountFen = amountFen;
            this.payType = payType;
            this.detailsId = detailsId;
            this.tradeType = tradeType;
            this.status = status;
            this.transactionId = transactionId;
        }
    }

}
