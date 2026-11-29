package co.yixiang.yshop.module.pay.weixin;

/**
 * 当前登录用户在对应渠道上的身份。实现不得记录或返回到日志。
 */
public interface WeixinPayerIdentity {

    /**
     * @return 对应渠道的 openid。没有则返回 null
     */
    String openid(long uid, String detailsId);

}
