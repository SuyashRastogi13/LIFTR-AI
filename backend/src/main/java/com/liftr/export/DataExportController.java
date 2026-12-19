package com.liftr.export;

import com.liftr.common.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Download my data": a PDF of everything the logged-in user has stored. */
@Tag(name = "Export")
@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class DataExportController {

    private final DataExportService exportService;

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> pdf(@AuthenticationPrincipal AuthUser me) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("liftr-ai-my-data.pdf").build().toString())
                .body(exportService.buildPdf(me.id()));
    }

    /** "Download summary": this month so far, the same PDF the month-end email sends. */
    @GetMapping("/pdf/month")
    public ResponseEntity<byte[]> monthSoFar(@AuthenticationPrincipal AuthUser me) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("liftr-ai-summary.pdf").build().toString())
                .body(exportService.buildCurrentMonthPdf(me.id()));
    }
}
