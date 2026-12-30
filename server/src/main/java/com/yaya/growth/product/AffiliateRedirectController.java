package com.yaya.growth.product;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yaya.growth.product.mapper.AffiliateClickMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Web 端转链后的 302 中转。
 *
 * <p>前端不再直接把用户送到联盟域名，而是跳转到
 * {@code /go/{clickId}}：这里校验点击状态与归因窗口，再 302 到
 * Adapter 生成的推广落地页。好处是：</p>
 * <ul>
 *   <li>真实联盟链接可随时在服务端替换，前端不感知；</li>
 *   <li>可在此追加跳转日志、频控与失效兜底；</li>
 *   <li>搜索引擎与 AI 爬虫不会把 /go 页面当作内容页索引（noindex + no-store）。</li>
 * </ul>
 */
@Controller
@RequestMapping("/go")
public class AffiliateRedirectController {

    private final AffiliateClickMapper clickMapper;
    private final String webBaseUrl;

    public AffiliateRedirectController(AffiliateClickMapper clickMapper,
                                       @Value("${app.web.base-url:http://localhost:3100}") String webBaseUrl) {
        this.clickMapper = clickMapper;
        this.webBaseUrl = webBaseUrl.endsWith("/")
                ? webBaseUrl.substring(0, webBaseUrl.length() - 1) : webBaseUrl;
    }

    @GetMapping("/{clickId}")
    public ResponseEntity<String> go(@PathVariable String clickId) {
        AffiliateClick click = clickMapper.selectOne(Wrappers.<AffiliateClick>lambdaQuery()
                .eq(AffiliateClick::getClickId, clickId)
                .last("LIMIT 1"));
        if (click == null) {
            return fail("链接不存在或已失效", HttpStatusText.NOT_FOUND);
        }
        if (!"READY".equals(click.getStatus()) || click.getRedirectUrl() == null
                || click.getRedirectUrl().isBlank()) {
            return fail("转链未完成，请回到商品页重新点击购买", HttpStatusText.BAD_GATEWAY);
        }
        if (click.getExpiresAt() != null && click.getExpiresAt().isBefore(LocalDateTime.now())) {
            return fail("推广链接已超过归因窗口，请回到商品页重新获取", HttpStatusText.GONE);
        }
        return ResponseEntity.status(302)
                .location(URI.create(click.getRedirectUrl()))
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex, nofollow")
                .build();
    }

    private ResponseEntity<String> fail(String message, int status) {
        String html = "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta name=\"robots\" content=\"noindex,nofollow\"><title>跳转失败 · 芽芽成长</title></head>"
                + "<body style=\"margin:0;padding:56px 24px;background:#FFFBF5;color:#22231F;"
                + "font-family:'PingFang SC','Microsoft YaHei',sans-serif;text-align:center\">"
                + "<h1 style=\"font-size:19px\">暂时无法跳转</h1>"
                + "<p style=\"font-size:14px;color:#5A5E55;line-height:1.7\">" + message + "</p>"
                + "<p><a style=\"display:inline-block;margin-top:12px;padding:12px 22px;border-radius:14px;"
                + "background:#2F7454;color:#fff;text-decoration:none;font-size:14px\" href=\"" + webBaseUrl
                + "/shop\">返回好物列表</a></p></body></html>";
        return ResponseEntity.status(status)
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex, nofollow")
                .body(html);
    }

    private static final class HttpStatusText {
        private static final int NOT_FOUND = 404;
        private static final int GONE = 410;
        private static final int BAD_GATEWAY = 502;
    }
}
