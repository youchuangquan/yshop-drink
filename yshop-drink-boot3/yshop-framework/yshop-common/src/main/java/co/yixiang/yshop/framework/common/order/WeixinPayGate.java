package co.yixiang.yshop.framework.common.order;

/**
 * 微信是否接通。只保存布尔位和渠道名，不保存、不返回商户密钥。
 * 商户配置不齐时失败，对外只报告 {@link #MISSING_ACCESS}。
 * 两家店这一轮共用一套商户配置，不按门店再选一套。
 */
public final class WeixinPayGate {

    public static final String MISSING_ACCESS = "缺访问途径";

    public static final String OPENID_MISSING = "支付身份未就绪";

    public static final String DETAILS_MINIAPP = "wx_miniapp";

    public static final String DETAILS_WECHAT = "wx_wechat";

    public static final String DETAILS_H5 = "wx_h5";

    private static final ThreadLocal<Boolean> CONNECTED = new ThreadLocal<>();

    private static final ThreadLocal<String> CALLBACK_DETAILS = new ThreadLocal<>();

    private WeixinPayGate() {
    }

    /**
     * 只有当前线程在对账期间显式接通时，微信才是可入账渠道。
     * 默认关闭。预下单不会把这里打开。
     */
    public static boolean connected() {
        return Boolean.TRUE.equals(CONNECTED.get());
    }

    public static void bind(boolean connected) {
        if (connected) {
            CONNECTED.set(Boolean.TRUE);
        } else {
            CONNECTED.remove();
        }
    }

    public static void clear() {
        CONNECTED.remove();
    }

    public static void bindCallback(String detailsId) {
        CALLBACK_DETAILS.set(detailsId);
    }

    public static String callbackDetailsId() {
        return CALLBACK_DETAILS.get();
    }

    public static void clearCallback() {
        CALLBACK_DETAILS.remove();
    }

    /**
     * 已有的 from。不接受调用方传入的 detailsId。
     * routine 小程序，wechat 公众号，h5 是 H5。其它来源没有对应渠道。
     */
    public static String detailsIdOf(String from) {
        if (from == null) {
            return null;
        }
        String value = from.trim();
        if ("routine".equals(value)) {
            return DETAILS_MINIAPP;
        }
        if ("wechat".equals(value)) {
            return DETAILS_WECHAT;
        }
        if ("h5".equals(value)) {
            return DETAILS_H5;
        }
        return null;
    }

    public static boolean jsapi(String detailsId) {
        return DETAILS_MINIAPP.equals(detailsId) || DETAILS_WECHAT.equals(detailsId);
    }

    /**
     * 支付页已经认识的 trade_type。
     */
    public static String tradeType(String detailsId) {
        if (DETAILS_MINIAPP.equals(detailsId)) {
            return "JSAPI";
        }
        if (DETAILS_WECHAT.equals(detailsId)) {
            return "W-JSAPI";
        }
        if (DETAILS_H5.equals(detailsId)) {
            return "MWEB";
        }
        return null;
    }

    /**
     * 发给统一下单的交易方式。公众号页面标记是 W-JSAPI，下单仍是 JSAPI。
     */
    public static String wayTrade(String detailsId) {
        if (DETAILS_H5.equals(detailsId)) {
            return "MWEB";
        }
        if (jsapi(detailsId)) {
            return "JSAPI";
        }
        return null;
    }

    /**
     * 商户配置是否齐。四个布尔位都不携带密钥内容。
     */
    public static final class Presence {

        public final boolean appPresent;

        public final boolean mchPresent;

        public final boolean keyPresent;

        public final boolean notifyPresent;

        public Presence(boolean appPresent, boolean mchPresent, boolean keyPresent, boolean notifyPresent) {
            this.appPresent = appPresent;
            this.mchPresent = mchPresent;
            this.keyPresent = keyPresent;
            this.notifyPresent = notifyPresent;
        }

        public boolean connected() {
            return appPresent && mchPresent && keyPresent && notifyPresent;
        }

    }

}
