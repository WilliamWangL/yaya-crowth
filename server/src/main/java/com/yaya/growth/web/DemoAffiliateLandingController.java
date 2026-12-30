package com.yaya.growth.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 演示环境联盟落地页。
 *
 * <p>mock 模式下各 Adapter 生成的 redirectUrl 指向本页，使「Web 端转链后
 * 302 直接跳转」在本地也能完整走通。接入真实联盟后把
 * {@code app.affiliate.demo-redirect-base} 换成真实转链域名即可，
 * 本页仅保留为联调兜底。</p>
 */
@RestController
@RequestMapping("/demo/affiliate")
public class DemoAffiliateLandingController {

    private final String mode;

    public DemoAffiliateLandingController(@Value("${app.affiliate.mode:mock}") String mode) {
        this.mode = mode;
    }

    @GetMapping(value = "/{platform}", produces = "text/html;charset=UTF-8")
    public ResponseEntity<String> landing(@PathVariable String platform,
                                          @RequestParam(name = "product_id", required = false) String productId,
                                          @RequestParam(name = "custom_parameters", required = false) String customParameters,
                                          @RequestParam(name = "subUnionId", required = false) String subUnionId,
                                          @RequestParam(name = "adzone_id", required = false) String adzoneId) {
        String label = switch (platform.toUpperCase(Locale.ROOT)) {
            case "TAOBAO" -> "淘宝";
            case "JD" -> "京东";
            case "PDD" -> "拼多多";
            default -> platform;
        };
        String tracking = customParameters != null ? customParameters
                : subUnionId != null ? "subUnionId=" + subUnionId
                : adzoneId != null ? "adzone_id=" + adzoneId : "-";
        String html = "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta name=\"robots\" content=\"noindex,nofollow\">"
                + "<title>" + label + "联盟落地页 · 演示</title></head>"
                + "<body style=\"margin:0;background:#FFFBF5;color:#22231F;font-family:'PingFang SC',"
                + "'Microsoft YaHei',sans-serif\"><main style=\"max-width:420px;margin:0 auto;padding:40px 22px\">"
                + "<div style=\"background:linear-gradient(135deg,#2E6A4E,#66BE90);color:#fff;border-radius:20px;"
                + "padding:22px\"><div style=\"font-size:12px;opacity:.85\">联盟转链成功</div>"
                + "<h1 style=\"font-size:22px;margin:6px 0 4px\">即将前往" + label + "</h1>"
                + "<p style=\"font-size:12px;opacity:.85;line-height:1.7;margin:0\">"
                + "正式环境会在此处进入 " + label + " 官方推广落地页，并自动带上归因参数。</p></div>"
                + "<section style=\"background:#fff;border-radius:16px;padding:16px;margin-top:14px;"
                + "box-shadow:0 2px 10px rgba(72,62,42,.06);font-size:13px;line-height:2\">"
                + "<div>平台：<b>" + label + "</b></div>"
                + "<div>商品 ID：" + (productId == null ? "-" : productId) + "</div>"
                + "<div>归因参数：<code style=\"word-break:break-all;font-size:12px\">" + tracking + "</code></div>"
                + "<div>转链模式：" + mode + "</div></section>"
                + "<p style=\"font-size:11px;color:#969A90;line-height:1.7;margin-top:14px\">"
                + "该页面为本地演示兜底，不产生真实交易；含推广链接说明见芽芽成长 Web 端商品详情页。</p>"
                + "</main></body></html>";
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex, nofollow")
                .body(html);
    }
}
