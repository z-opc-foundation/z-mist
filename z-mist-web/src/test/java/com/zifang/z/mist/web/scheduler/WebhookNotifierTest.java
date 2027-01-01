package com.zifang.z.mist.web.scheduler;

import com.zifang.z.mist.core.domain.entity.ZMistNotificationLog;
import com.zifang.z.mist.core.domain.mapper.ZMistNotificationLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * FEATURE065 T3: WebhookNotifier payload 构建与发送落库测试.
 */
class WebhookNotifierTest {

    private WebhookNotifier notifier;
    private ZMistNotificationLogMapper mapper;

    @BeforeEach
    void setUp() {
        notifier = new WebhookNotifier();
        mapper = mock(ZMistNotificationLogMapper.class);
        ReflectionTestUtils.setField(notifier, "notificationLogMapper", mapper);
    }

    @Test
    @DisplayName("escapeJson 转义反斜杠/引号/换行/回车，null 退化为空串")
    void escapeJson() {
        assertEquals("", WebhookNotifier.escapeJson(null));
        assertEquals("a\\\"b\\\\c\\nd\\re", WebhookNotifier.escapeJson("a\"b\\c\nd\re"));
        assertFalse(WebhookNotifier.escapeJson("x\ny").contains("\n"));
    }

    @Test
    @DisplayName("钉钉/企业微信 payload 为 text 消息且带 [z-mist] 关键词前缀")
    void dingtalkAndWecomPayload() {
        for (String channel : new String[]{"dingtalk", "wecom"}) {
            String json = notifier.buildJsonBody(channel, "expiring - k1", "密钥即将过期");
            assertTrue(json.contains("\"msgtype\":\"text\""), channel + ": " + json);
            assertTrue(json.contains("\"content\":\"[z-mist] expiring - k1\\n密钥即将过期\""), channel + ": " + json);
        }
    }

    @Test
    @DisplayName("飞书 payload 使用 msg_type/text 结构")
    void feishuPayload() {
        String json = notifier.buildJsonBody("feishu", "轮换失败", "rotate_now 抛异常");
        assertTrue(json.contains("\"msg_type\":\"text\""), json);
        assertTrue(json.contains("\"text\":\"[z-mist] 轮换失败\\nrotate_now 抛异常\""), json);
    }

    @Test
    @DisplayName("通用 payload 含 title/message/source/timestamp 且标题消息经过转义")
    void genericPayload() {
        String json = notifier.buildJsonBody("generic", "标题\"A\"", "行1\n行2");
        assertTrue(json.contains("\"title\":\"标题\\\"A\\\"\""), json);
        assertTrue(json.contains("\"message\":\"行1\\n行2\""), json);
        assertTrue(json.contains("\"source\":\"z-mist\""), json);
        assertTrue(json.matches(".*\"timestamp\":\"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*\"}"), json);
    }

    @Test
    @DisplayName("log 渠道不发 HTTP：写入成功日志行，payload 为 [title] message")
    void logChannelWritesSuccessRow() {
        notifier.send("expiring", "k1", "g1", "ns1", "log", null, "标题", "正文");

        ArgumentCaptor<ZMistNotificationLog> captor = ArgumentCaptor.forClass(ZMistNotificationLog.class);
        verify(mapper).insert(captor.capture());
        ZMistNotificationLog row = captor.getValue();
        assertEquals("expiring", row.getNotifyType());
        assertEquals("k1", row.getSecretKey());
        assertEquals("log", row.getChannel());
        assertEquals("[标题] 正文", row.getPayload());
        assertEquals(1, row.getSuccess());
    }

    @Test
    @DisplayName("HTTP 目标非法时异常被吞并记失败行，不向外抛")
    void sendFailureRecordedWithoutThrowing() {
        notifier.send("rotation_failed", "k2", "g1", "ns1", "generic", "not-a-valid-url", "标题", "正文");

        ArgumentCaptor<ZMistNotificationLog> captor = ArgumentCaptor.forClass(ZMistNotificationLog.class);
        verify(mapper).insert(captor.capture());
        ZMistNotificationLog row = captor.getValue();
        assertEquals(0, row.getSuccess());
        assertTrue(row.getErrorMessage() != null && !row.getErrorMessage().isEmpty());
    }
}
