package com.campus.erp.library;

import com.campus.erp.library.LibraryDtos.BookRequest;
import com.campus.erp.library.LibraryDtos.BookResponse;
import com.campus.erp.library.LibraryDtos.CopyRequest;
import com.campus.erp.library.LibraryDtos.LoanRequest;
import com.campus.erp.library.LibraryDtos.LoanResponse;
import com.campus.erp.library.LibraryDtos.RuleRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class LibraryController {

    private final LibraryService libraryService;

    public LibraryController(LibraryService libraryService) {
        this.libraryService = libraryService;
    }

    @PostMapping("/books")
    @PreAuthorize("hasAuthority('library.manage')")
    public BookResponse create(@Valid @RequestBody BookRequest request) {
        return libraryService.createBook(request);
    }

    @GetMapping("/books")
    @PreAuthorize("hasAnyAuthority('library.manage','attendance.read')")
    public List<BookResponse> list() {
        return libraryService.listBooks();
    }

    @PostMapping("/books/{id}/copies")
    @PreAuthorize("hasAuthority('library.manage')")
    public java.util.Map<String, Long> copy(@PathVariable Long id, @Valid @RequestBody CopyRequest request) {
        return java.util.Map.of("id", libraryService.addCopy(id, request));
    }

    @PostMapping("/books/{id}/deactivate")
    @PreAuthorize("hasAuthority('library.manage')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        libraryService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/library-rules")
    @PreAuthorize("hasAuthority('library.manage')")
    public ResponseEntity<Void> rules(@Valid @RequestBody RuleRequest request) {
        libraryService.saveRules(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/loans")
    @PreAuthorize("hasAuthority('library.manage')")
    public LoanResponse issue(@Valid @RequestBody LoanRequest request) {
        return libraryService.issue(request);
    }

    @PostMapping("/loans/{id}/return")
    @PreAuthorize("hasAuthority('library.manage')")
    public LoanResponse giveBack(@PathVariable Long id) {
        return libraryService.giveBack(id);
    }

    @GetMapping("/students/{id}/library")
    @PreAuthorize("hasAnyAuthority('library.manage','attendance.read')")
    public List<LoanResponse> history(@PathVariable Long id) {
        return libraryService.history(id);
    }
}
