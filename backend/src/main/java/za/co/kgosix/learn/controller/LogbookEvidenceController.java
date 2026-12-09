package za.co.kgosix.learn.controller;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import za.co.kgosix.learn.dto.*;
import za.co.kgosix.learn.service.LogbookEvidenceService;
@RestController @RequestMapping("/api/logbook-entries")
public class LogbookEvidenceController {
 private final LogbookEvidenceService service; public LogbookEvidenceController(LogbookEvidenceService service){this.service=service;}
 @PostMapping(value="/{entryId}/evidence",consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED) public LogbookEvidenceResponse upload(@PathVariable Long entryId,@RequestParam("file") MultipartFile file){return service.upload(entryId,file);}
 @GetMapping("/{entryId}/evidence") public List<LogbookEvidenceResponse> list(@PathVariable Long entryId){return service.list(entryId);}
 @GetMapping("/evidence/{evidenceId}/download") public EvidenceDownloadResponse download(@PathVariable Long evidenceId){return service.download(evidenceId);}
}
