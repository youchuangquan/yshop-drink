package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.module.pay.config.MerchantPayServiceConfigurer;
import co.yixiang.yshop.module.pay.config.handlers.AliPayMessageHandler;
import co.yixiang.yshop.module.pay.config.handlers.WxPayMessageHandler;
import co.yixiang.yshop.module.pay.dal.mysql.intent.PaymentIntentMapper;
import co.yixiang.yshop.module.pay.dal.mysql.merchantdetails.WeixinMerchantPresenceMapper;
import co.yixiang.yshop.framework.mq.redis.core.RedisMQTemplate;
import co.yixiang.yshop.module.pay.mq.producer.PayNoticeProducer;
import co.yixiang.yshop.module.pay.weixin.WeixinNotifyAcceptor;
import co.yixiang.yshop.module.pay.weixin.WeixinPayerIdentity;
import co.yixiang.yshop.module.pay.weixin.WeixinSettlement;
import com.egzosn.pay.spring.boot.autoconfigue.PayAutoConfiguration;
import com.egzosn.pay.spring.boot.core.PayServiceManager;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * 用仓库里的 egzosn 自动配置把预下单和回调装进同一个上下文。
 * 不打开 lazy-initialization。这条环回来时，上下文刷新会失败。
 */
class WeixinStartupCycleTest {

    @Test
    void officialPayWiringStartsWithoutAPreorderNotifyCycle() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("repo", Map.of(
                "spring.main.allow-circular-references", "true"
        )));
        assertFalse(Boolean.parseBoolean(environment.getProperty("spring.main.lazy-initialization")));

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.setEnvironment(environment);
            context.register(
                    PayAutoConfiguration.class,
                    MerchantPayServiceConfigurer.class,
                    WxPayMessageHandler.class,
                    AliPayMessageHandler.class,
                    EgzosnWeixinPreorder.class,
                    PayNoticeProducer.class,
                    WeixinMerchantPresence.class,
                    PaymentIntentStore.class,
                    WeixinPayGateway.class,
                    WeixinNotifyService.class,
                    CycleFixtures.class
            );
            context.refresh();

            assertNotNull(context.getBean(PayServiceManager.class));
            assertNotNull(context.getBean(WeixinPayGateway.class));
            WeixinNotifyAcceptor acceptor = context.getBean(WeixinNotifyAcceptor.class);
            assertTrue(acceptor instanceof WeixinNotifyService);
            assertFalse(acceptor instanceof WeixinPayGateway);
            assertNotNull(context.getBean(WxPayMessageHandler.class));
        }
    }

    @Configuration
    static class CycleFixtures {

        @Bean
        JdbcTemplate jdbcTemplate() {
            return mock(JdbcTemplate.class);
        }

        @Bean
        RedisMQTemplate redisMQTemplate() {
            return mock(RedisMQTemplate.class);
        }

        @Bean
        WeixinMerchantPresenceMapper weixinMerchantPresenceMapper() {
            return mock(WeixinMerchantPresenceMapper.class);
        }

        @Bean
        PaymentIntentMapper paymentIntentMapper() {
            return mock(PaymentIntentMapper.class);
        }

        @Bean
        WeixinPayerIdentity weixinPayerIdentity() {
            return (uid, detailsId) -> null;
        }

        @Bean
        WeixinSettlement orderSettlement() {
            return new WeixinSettlement() {
                @Override
                public boolean supports(String targetType) {
                    return "ORDER".equals(targetType);
                }

                @Override
                public boolean reconcile(String targetId, int amountFen, String notifyKey) {
                    return false;
                }
            };
        }
    }

}
