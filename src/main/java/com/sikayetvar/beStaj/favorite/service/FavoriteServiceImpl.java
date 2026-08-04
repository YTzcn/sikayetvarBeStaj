package com.sikayetvar.beStaj.favorite.service;

import com.sikayetvar.beStaj.auth.entity.User;
import com.sikayetvar.beStaj.auth.repository.UserRepository;
import com.sikayetvar.beStaj.book.dto.AuthorResponse;
import com.sikayetvar.beStaj.book.dto.BookResponse;
import com.sikayetvar.beStaj.book.entity.Book;
import com.sikayetvar.beStaj.book.repository.BookRepository;
import com.sikayetvar.beStaj.common.exception.ResourceNotFoundException;
import com.sikayetvar.beStaj.favorite.dto.FavoriteResponse;
import com.sikayetvar.beStaj.favorite.entity.Favorite;
import com.sikayetvar.beStaj.favorite.exception.DuplicateFavoriteException;
import com.sikayetvar.beStaj.favorite.repository.FavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public FavoriteResponse addFavorite(Long bookId, String username) {

        Book book = findBookOrThrow(bookId);
        User user = findUserOrThrow(username);

        Favorite favorite = favoriteRepository.findAnyByBookIdAndUserIdNative(bookId, user.getId())
                .map(existing -> reactivateOrThrow(existing, bookId))
                .orElseGet(() -> favoriteRepository.save(new Favorite(book, user)));

        return toResponse(favorite);
    }

    @Override
    @Transactional
    public void removeFavorite(Long bookId, String username) {

        User user = findUserOrThrow(username);
        Favorite favorite = favoriteRepository.findByBookIdAndUserId(bookId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("favori", bookId));

        favorite.delete();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookResponse> getFavoritesForUser(String username) {

        User user = findUserOrThrow(username);

        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(favorite -> toBookResponse(favorite.getBook()))
                .toList();
    }

    private Favorite reactivateOrThrow(Favorite existing, Long bookId) {
        if (!existing.isDeleted())
            throw new DuplicateFavoriteException(bookId);

        existing.restore();
        return existing;
    }

    private Book findBookOrThrow(Long bookId) {
        return bookRepository.findById(bookId).orElseThrow(() -> new ResourceNotFoundException("kitap", bookId));
    }

    private User findUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("kullanıcı", username));
    }

    private FavoriteResponse toResponse(Favorite favorite) {
        return new FavoriteResponse(favorite.getId(), favorite.getBook().getId(), favorite.getCreatedAt());
    }

    private BookResponse toBookResponse(Book book) {
        List<AuthorResponse> authors = book.getAuthors().stream()
                .map(author -> new AuthorResponse(author.getId(), author.getName()))
                .toList();
        return new BookResponse(book.getId(), book.getTitle(), book.getIsbn(), book.getPublishedYear(), authors);
    }
}
