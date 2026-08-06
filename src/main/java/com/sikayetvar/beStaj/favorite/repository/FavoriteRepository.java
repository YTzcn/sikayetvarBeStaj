package com.sikayetvar.beStaj.favorite.repository;

import com.sikayetvar.beStaj.favorite.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByBookIdAndUserId(Long bookId, Long userId);

    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);

    // native query: @SQLRestriction("deleted = false") native sorgulara uygulanmaz (Book.java'daki
    // findByAuthorNameNative ile aynı gerekçe), bu yüzden soft-silinmiş favoriyi de görebiliyoruz
    @Query(value = "SELECT * FROM favorites WHERE book_id = :bookId AND user_id = :userId", nativeQuery = true)
    Optional<Favorite> findAnyByBookIdAndUserIdNative(@Param("bookId") Long bookId, @Param("userId") Long userId);

    @Query("SELECT f.user.id FROM Favorite f WHERE f.book.id = :bookId")
    List<Long> findUserIdsByBookId(@Param("bookId") Long bookId);

    @Query("SELECT f.book.id FROM Favorite f WHERE f.user.id = :userId")
    List<Long> findBookIdsByUserId(@Param("userId") Long userId);
}
