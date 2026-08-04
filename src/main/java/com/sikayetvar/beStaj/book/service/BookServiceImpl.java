package com.sikayetvar.beStaj.book.service;

import com.sikayetvar.beStaj.ai.service.AiChatService;
import com.sikayetvar.beStaj.book.dto.AuthorResponse;
import com.sikayetvar.beStaj.book.dto.B1BookCreateRequest;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.book.dto.B4BookUpdateRequest;
import com.sikayetvar.beStaj.book.dto.BookTagsResponse;
import com.sikayetvar.beStaj.book.entity.Author;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.exception.DuplicateIsbnException;
import com.sikayetvar.beStaj.book.exception.TagParsingException;
import com.sikayetvar.beStaj.book.repository.AuthorRepository;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.book.repository.BookSpecifications;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BookServiceImpl implements BookService {

    static final String TAG_PROMPT_TEMPLATE =
            "Aşağıdaki kitap bilgilerine göre tam olarak 3 anahtar kelime/etiket öner.\n"
                    + "Yanıtı sadece şu JSON formatında ver, başka açıklama ekleme: {\"tags\":[\"a\",\"b\",\"c\"]}\n"
                    + "Başlık: %s\n"
                    + "Yazar(lar): %s\n"
                    + "Yayın Yılı: %s";

    final BookRepository bookRepository;
    final AuthorRepository authorRepository;
    final AiChatService aiChatService;
    final TransactionTemplate transactionTemplate;
    final ObjectMapper objectMapper;

    @Override
    @Transactional
    public BookResponse createBook(B1BookCreateRequest request) {

        requireIsbnAvailable(request.isbn(), null);

        Book book = new Book(request.title(), request.isbn(), request.publishedYear());
        request.authorNames().forEach(name -> book.addAuthor(resolveAuthor(name)));

        Book saved = bookRepository.save(book);

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookResponse> listBooks() {
        return bookRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookResponse> searchBooksByTitle(String title) {
        return bookRepository.searchByTitle(title).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookResponse> searchBooksByAuthor(String authorName) {
        return bookRepository.findByAuthorNameNative(authorName).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookResponse> filterBooks(
            Long id,
            String title,
            String isbn,
            Integer publishedYear,
            String authorName
    ) {

        Specification<Book> spec = null;
        if (id != null)
            spec = combine(spec, BookSpecifications.idEquals(id));
        if (title != null && !title.isBlank())
            spec = combine(spec, BookSpecifications.titleContains(title));
        if (isbn != null && !isbn.isBlank())
            spec = combine(spec, BookSpecifications.isbnEquals(isbn));
        if (publishedYear != null)
            spec = combine(spec, BookSpecifications.publishedYearEquals(publishedYear));
        if (authorName != null && !authorName.isBlank())
            spec = combine(spec, BookSpecifications.authorNameContains(authorName));

        return bookRepository.findAll(spec).stream()
                .map(this::toResponse)
                .toList();
    }

    private static Specification<Book> combine(Specification<Book> spec, Specification<Book> next) {
        return spec == null ? next : spec.and(next);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookResponse> findBooksPublishedAfter(Integer year) {
        return bookRepository.findBooksPublishedAfter(year).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BookResponse getBookById(Long id) {
        return toResponse(findBookOrThrow(id));
    }

    /**
     * Kitabın kayıtlı etiketlerini döner, hiç üretilmemişse boş liste döner.
     *
     * @param id Etiketleri getirilecek kitabın id değeri
     * @return Kitabın kayıtlı etiketleri
     */
    @Override
    @Transactional(readOnly = true)
    public BookTagsResponse getTags(Long id) {
        return new BookTagsResponse(List.copyOf(findBookOrThrow(id).getTags()));
    }

    /**
     * Kitap için AI ile 3 anahtar kelime/etiket üretip kalıcı olarak kaydeder.
     * Daha önce üretilmişse tekrar AI'a gitmeden mevcut etiketleri döner.
     * OpenAI çağrısı transaction dışında yapılır, sadece veritabanı yazımı transaction içindedir,
     * böylece dış API beklenirken transaction/connection pool açık kalmaz.
     *
     * @param id Etiketleri üretilecek kitabın id değeri
     * @return Kitabın 3 etiketi
     */
    @Override
    public BookTagsResponse generateTags(Long id) {

        Book book = findBookOrThrow(id);

        if (!book.getTags().isEmpty())
            return new BookTagsResponse(List.copyOf(book.getTags()));

        List<String> tags = parseTags(aiChatService.getChatReply(buildTagPrompt(book)));
        log.info("Kitap {} için {} etiket üretildi", id, tags);

        return transactionTemplate.execute(status -> {
            Book freshBook = findBookOrThrow(id);
            freshBook.assignTags(tags);
            return new BookTagsResponse(List.copyOf(freshBook.getTags()));
        });
    }

    @Override
    @Transactional
    public BookResponse updateBook(Long id, B4BookUpdateRequest request) {

        Book book = findBookOrThrow(id);
        requireIsbnAvailable(request.getIsbn(), id);
        book.setTitle(request.getTitle());
        book.setIsbn(request.getIsbn());
        book.setPublishedYear(request.getPublishedYear());
        book.getAuthors().clear();
        request.getAuthorNames().forEach(name -> book.addAuthor(resolveAuthor(name)));

        return toResponse(book);
    }

    @Override
    @Transactional
    public void deleteBook(Long id) {

        Book book = findBookOrThrow(id);
        book.delete();
    }

    private Book findBookOrThrow(Long id) {
        return bookRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("kitap", id));
    }

    private void requireIsbnAvailable(String isbn, Long currentBookId) {
        if (isbn == null)
            return;
        bookRepository.findByIsbn(isbn)
                .filter(existing -> currentBookId == null || !Objects.equals(existing.getId(), currentBookId))
                .ifPresent(existing -> {
                    throw new DuplicateIsbnException(isbn);
                });
    }

    private Author resolveAuthor(String name) {
        return authorRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> authorRepository.save(new Author(name)));
    }

    private BookResponse toResponse(Book book) {

        List<AuthorResponse> authors = book.getAuthors().stream()
                .map(author -> new AuthorResponse(author.getId(), author.getName()))
                .toList();

        return new BookResponse(book.getId(), book.getTitle(), book.getIsbn(), book.getPublishedYear(), authors);
    }

    private String buildTagPrompt(Book book) {

        String authorNames = book.getAuthors().stream()
                .map(Author::getName)
                .collect(Collectors.joining(", "));

        return String.format(TAG_PROMPT_TEMPLATE, book.getTitle(), authorNames, book.getPublishedYear());
    }

    private List<String> parseTags(String reply) {

        TagsPayload payload;
        try {
            payload = objectMapper.readValue(reply, TagsPayload.class);
        } catch (JacksonException exception) {
            log.error(exception.getMessage(), exception);
            throw new TagParsingException("OpenAI modelinden geçerli bir JSON yanıtı alınamadı.", exception);
        }

        if (payload.tags() == null || payload.tags().size() != 3)
            throw new TagParsingException("OpenAI modelinden tam olarak 3 etiket alınamadı.");

        return payload.tags();
    }

    private record TagsPayload(List<String> tags) {
    }
}
