package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.framework.tenant.core.aop.TenantIgnore;
import co.yixiang.yshop.module.pay.dal.mysql.merchantdetails.WeixinMerchantPresenceMapper;
import com.egzosn.pay.spring.boot.core.PayServiceManager;
import com.egzosn.pay.spring.boot.core.bean.MerchantPayOrder;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 沿用 egzosn 的统一下单。失败时不把渠道返回体带出去。
 */
@Component
public class EgzosnWeixinPreorder implements WeixinCheckout.PreorderClient {

    @Resource
    private PayServiceManager payServiceManager;
    @Resource
    private WeixinMerchantPresenceMapper presenceMapper;

    @Override
    @TenantIgnore
    public Object preorder(String detailsId, String wayTrade, String subject, int amountFen, String outTradeNo,
                           String openid) {
        String title = subject == null || subject.isBlank() ? "订单支付" : subject;
        MerchantPayOrder payOrder = new MerchantPayOrder(detailsId, wayTrade, title, title,
                BigDecimal.valueOf(amountFen, 2), outTradeNo);
        if (openid != null && !openid.isBlank()) {
            payOrder.setOpenid(openid);
        }
        Map<String, Object> info;
        try {
            info = payServiceManager.getOrderInfo(payOrder);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("preorder");
        }
        if (info == null) {
            throw new IllegalStateException("preorder");
        }
        if (!"MWEB".equals(wayTrade)) {
            return info;
        }
        Object mweb = info.get("mweb_url");
        if (mweb == null || String.valueOf(mweb).isBlank()) {
            throw new IllegalStateException("preorder");
        }
        String url = String.valueOf(mweb);
        String redirect = presenceMapper.selectReturnUrl(detailsId);
        if (redirect == null || redirect.isBlank()) {
            return url;
        }
        return url + "&redirect_url=" + URLEncoder.encode(redirect, StandardCharsets.UTF_8);
    }

}
