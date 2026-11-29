package co.yixiang.yshop.module.pay.dal.mysql.merchantdetails;

import co.yixiang.yshop.module.pay.dal.dataobject.merchantdetails.WeixinPresenceRow;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeixinMerchantPresenceMapperTest {

    @Test
    void presenceQueryReturnsFlagsOnly() throws Exception {
        Method method = WeixinMerchantPresenceMapper.class.getMethod("selectPresence", String.class);
        String sql = method.getAnnotation(Select.class).value()[0].toLowerCase();
        assertTrue(sql.contains("then 1 else 0"));
        assertTrue(sql.contains("as appPresent".toLowerCase()));
        assertTrue(sql.contains("as mchPresent".toLowerCase()));
        assertTrue(sql.contains("as keyPresent".toLowerCase()));
        assertTrue(sql.contains("as notifyPresent".toLowerCase()));
        assertFalse(sql.contains("key_public"));
        assertFalse(sql.contains("key_cert"));
        assertFalse(sql.contains("key_cert_pwd"));
        for (Field field : WeixinPresenceRow.class.getDeclaredFields()) {
            assertFalse(CharSequence.class.isAssignableFrom(field.getType()), field.getName());
        }

        String redirect = WeixinMerchantPresenceMapper.class.getMethod("selectReturnUrl", String.class)
                .getAnnotation(Select.class).value()[0].toLowerCase();
        assertTrue(redirect.startsWith("select return_url "));
        assertFalse(redirect.contains("key_private"));
        assertFalse(redirect.contains("appid"));
        assertFalse(redirect.contains("mch_id"));
    }

}
