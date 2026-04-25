// Backend source file for RecommendationService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.RecommendationDTO;
import org.example.bookmanage.VO.ListVO;
import org.example.bookmanage.entity.Book;
import org.example.bookmanage.entity.BorrowRecord;
import org.example.bookmanage.entity.Collection;
import org.example.bookmanage.entity.Rating;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.enumClass.RecommendationType;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.BookMapper;
import org.example.bookmanage.mapper.BorrowRecordMapper;
import org.example.bookmanage.mapper.CollectionMapper;
import org.example.bookmanage.mapper.RatingMapper;
import org.example.bookmanage.mapper.UserBehaviorMapper;
import org.example.bookmanage.mapper.UserMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import org.example.bookmanage.entity.UserBehavior;

@Service
public class RecommendationService {
    @Resource
    private BookMapper bookMapper;
    
    @Resource
    private UserMapper userMapper;
    
    @Resource
    private RatingMapper ratingMapper;
    
    @Resource
    private CollectionMapper collectionMapper;
    
    @Resource
    private BorrowRecordMapper borrowRecordMapper;
    
    @Resource
    private RfmService rfmService;
    
    @Resource
    private UserBehaviorMapper userBehaviorMapper;

    
    

    private User checkUserExists(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        return user;
    }
    
    

    private Set<Long> getUserInteractedBookIds(Long userId) {
        
        List<Rating> ratings = ratingMapper.selectList(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
        );
        
        
        List<Collection> collections = collectionMapper.selectList(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
        );
        
        
        List<BorrowRecord> borrows = borrowRecordMapper.selectList(
            new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
        );
        
        
        Set<Long> interactedBookIds = new HashSet<>();
        
        interactedBookIds.addAll(
            ratings.stream().map(Rating::getBookId).collect(Collectors.toSet())
        );
        
        interactedBookIds.addAll(
            collections.stream().map(Collection::getBookId).collect(Collectors.toSet())
        );
        
        interactedBookIds.addAll(
            borrows.stream().map(BorrowRecord::getBookId).collect(Collectors.toSet())
        );
        
        
        List<UserBehavior> views = userBehaviorMapper.selectList(
            new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getBehaviorType, 1)
        );
        interactedBookIds.addAll(
            views.stream().map(UserBehavior::getBookId).collect(Collectors.toSet())
        );
        
        return interactedBookIds;
    }
    
    

    private List<RecommendationDTO> buildRecommendationDTOs(
            Map<Long, Double> bookScores, 
            int limit, 
            int recommendationType) {
        
        if (bookScores.isEmpty()) {
            return Collections.emptyList();
        }
        
        
        List<Map.Entry<Long, Double>> sortedEntries = bookScores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toList());
        
        
        List<Long> bookIds = sortedEntries.stream()
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        if (bookIds.isEmpty()) {
            return Collections.emptyList();
        }
        
        List<Book> books = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .in(Book::getId, bookIds)
        );
        
        Map<Long, Book> bookMap = books.stream()
                .collect(Collectors.toMap(Book::getId, book -> book));
        
        
        List<RecommendationDTO> recommendations = new ArrayList<>();
        
        for (Map.Entry<Long, Double> entry : sortedEntries) {
            Long bookId = entry.getKey();
            Double score = entry.getValue();
            
            Book book = bookMap.get(bookId);
            if (book != null) {
                RecommendationDTO dto = new RecommendationDTO();
                dto.setBookId(bookId);
                dto.setTitle(book.getTitle());
                dto.setAuthor(book.getAuthor());
                dto.setCoverUrl(book.getCoverUrl());
                dto.setAvgScore(book.getAvgScore());
                dto.setRecommendationScore(new BigDecimal(score).setScale(4, RoundingMode.HALF_UP));
                dto.setRecommendationType(recommendationType);
                dto.setRecommendationTypeDesc(RecommendationType.getDescByValue(recommendationType));
                
                recommendations.add(dto);
            }
        }
        
        return recommendations;
    }
   
    

    private Map<Long, Map<Long, Integer>> getUserRatings() {
        
        List<Rating> allRatings = ratingMapper.selectList(null);
        
        
        Map<Long, Map<Long, Integer>> userRatings = new HashMap<>();
        
        for (Rating rating : allRatings) {
            userRatings.computeIfAbsent(rating.getUserId(), k -> new HashMap<>())
                    .put(rating.getBookId(), rating.getScore());
        }
        
        return userRatings;
    }
    
    

    private double calculateUserSimilarity(Map<Long, Integer> userRatings1, Map<Long, Integer> userRatings2) {
        
        Set<Long> commonBooks = new HashSet<>(userRatings1.keySet());
        commonBooks.retainAll(userRatings2.keySet());
        
        if (commonBooks.isEmpty()) {
            return 0.0;
        }
        
        
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (Long bookId : commonBooks) {
            int rating1 = userRatings1.get(bookId);
            int rating2 = userRatings2.get(bookId);
            
            dotProduct += rating1 * rating2;
            norm1 += Math.pow(rating1, 2);
            norm2 += Math.pow(rating2, 2);
        }
        
        
        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
    
    

    @Cacheable(value = "userCFRecommendations", key = "#userId + '_' + #limit")
    public ListVO<RecommendationDTO> getUserCFRecommendations(Long userId, Integer limit) {
        return new ListVO<>(doGetUserCFRecommendations(userId, limit));
    }

    private List<RecommendationDTO> doGetUserCFRecommendations(Long userId, Integer limit) {
        
        checkUserExists(userId);
        
        
        Set<Long> interactedBookIds = getUserInteractedBookIds(userId);
        
        
        Map<Long, Map<Long, Integer>> userRatings = getUserRatings();
        
        
        Map<Long, Integer> targetUserRatings = userRatings.getOrDefault(userId, new HashMap<>());
        
        
        if (targetUserRatings.isEmpty()) {
            return Collections.emptyList();
        }
        
        
        Map<Long, Double> userSimilarities = new HashMap<>();
        
        for (Map.Entry<Long, Map<Long, Integer>> entry : userRatings.entrySet()) {
            Long otherUserId = entry.getKey();
            Map<Long, Integer> otherUserRatings = entry.getValue();
            
            
            if (otherUserId.equals(userId)) {
                continue;
            }
            
            
            double similarity = calculateUserSimilarity(targetUserRatings, otherUserRatings);
            
            
            if (similarity > 0) {
                userSimilarities.put(otherUserId, similarity);
            }
        }
        
        
        List<Map.Entry<Long, Double>> similarUsers = userSimilarities.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(20) 
                .collect(Collectors.toList());
        
        
        Map<Long, Double> bookScores = new HashMap<>();
        
        for (Map.Entry<Long, Double> entry : similarUsers) {
            Long similarUserId = entry.getKey();
            Double similarity = entry.getValue();
            
            Map<Long, Integer> similarUserRatings = userRatings.get(similarUserId);
            
            
            for (Map.Entry<Long, Integer> ratingEntry : similarUserRatings.entrySet()) {
                Long bookId = ratingEntry.getKey();
                Integer rating = ratingEntry.getValue();
                
                
                if (interactedBookIds.contains(bookId)) {
                    continue;
                }
                
                
                Book book = bookMapper.selectById(bookId);
                if (book == null || book.getStatus() != 1) {
                    continue;
                }
                
                
                double score = similarity * rating;
                
                
                bookScores.merge(bookId, score, Double::sum);
            }
        }
        
        
        enhanceScoresWithBorrowAndCollection(userId, bookScores, interactedBookIds);
        
        
        return buildRecommendationDTOs(bookScores, limit, RecommendationType.USER_CF.getValue());
    }
    
    

    private void enhanceScoresWithBorrowAndCollection(Long userId, Map<Long, Double> bookScores, Set<Long> interactedBookIds) {
        
        Set<Long> borrowedCategories = new HashSet<>();
        Set<Long> collectedCategories = new HashSet<>();
        
        
        List<BorrowRecord> borrowRecords = borrowRecordMapper.selectList(
            new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
        );
        
        
        List<Collection> collections = collectionMapper.selectList(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
        );
        
        
        Set<Long> bookIds = new HashSet<>();
        bookIds.addAll(borrowRecords.stream().map(BorrowRecord::getBookId).collect(Collectors.toSet()));
        bookIds.addAll(collections.stream().map(Collection::getBookId).collect(Collectors.toSet()));
        
        if (!bookIds.isEmpty()) {
            List<Book> books = bookMapper.selectList(
                new LambdaQueryWrapper<Book>()
                    .in(Book::getId, bookIds)
            );
            
            Map<Long, Book> bookMap = books.stream()
                    .collect(Collectors.toMap(Book::getId, book -> book));
            
            
            for (BorrowRecord record : borrowRecords) {
                Book book = bookMap.get(record.getBookId());
                if (book != null && book.getCategoryId() != null) {
                    borrowedCategories.add(book.getCategoryId());
                }
            }
            
            
            for (Collection collection : collections) {
                Book book = bookMap.get(collection.getBookId());
                if (book != null && book.getCategoryId() != null) {
                    collectedCategories.add(book.getCategoryId());
                }
            }
        }
        
        
        if (borrowedCategories.isEmpty() && collectedCategories.isEmpty()) {
            return;
        }
        
        
        List<Book> candidateBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .in(bookScores.isEmpty() ? false : true, Book::getId, bookScores.keySet())
        );
        
        
        for (Book book : candidateBooks) {
            Long bookId = book.getId();
            
            
            if (interactedBookIds.contains(bookId)) {
                continue;
            }
            
            if (book.getCategoryId() != null) {
                
                if (borrowedCategories.contains(book.getCategoryId())) {
                    bookScores.merge(bookId, 1.2, (oldVal, newVal) -> oldVal * newVal);
                }
                
                
                if (collectedCategories.contains(book.getCategoryId())) {
                    bookScores.merge(bookId, 1.1, (oldVal, newVal) -> oldVal * newVal);
                }
            }
        }
    }
    
    

    private Map<Long, Map<Long, Double>> calculateBookSimilarities() {
        
        List<Rating> allRatings = ratingMapper.selectList(null);
        
        
        Map<Long, Map<Long, Integer>> bookRatings = new HashMap<>();
        
        
        List<Book> activeBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1)
                .select(Book::getId)
        );
        Set<Long> activeBookIds = activeBooks.stream()
                .map(Book::getId)
                .collect(Collectors.toSet());
        
        
        for (Rating rating : allRatings) {
            if (activeBookIds.contains(rating.getBookId())) {
                bookRatings.computeIfAbsent(rating.getBookId(), k -> new HashMap<>())
                        .put(rating.getUserId(), rating.getScore());
            }
        }
        
        
        Map<Long, Map<Long, Double>> bookSimilarities = new HashMap<>();
        
        List<Long> bookIds = new ArrayList<>(bookRatings.keySet());
        
        for (int i = 0; i < bookIds.size(); i++) {
            Long bookId1 = bookIds.get(i);
            Map<Long, Integer> ratings1 = bookRatings.get(bookId1);
            
            for (int j = i + 1; j < bookIds.size(); j++) {
                Long bookId2 = bookIds.get(j);
                Map<Long, Integer> ratings2 = bookRatings.get(bookId2);
                
                
                Set<Long> commonUsers = new HashSet<>(ratings1.keySet());
                commonUsers.retainAll(ratings2.keySet());
                
                if (commonUsers.isEmpty()) {
                    continue;
                }
                
                
                double dotProduct = 0.0;
                double norm1 = 0.0;
                double norm2 = 0.0;
                
                for (Long userId : commonUsers) {
                    int rating1 = ratings1.get(userId);
                    int rating2 = ratings2.get(userId);
                    
                    dotProduct += rating1 * rating2;
                    norm1 += Math.pow(rating1, 2);
                    norm2 += Math.pow(rating2, 2);
                }
                
                double similarity = 0.0;
                if (norm1 > 0 && norm2 > 0) {
                    similarity = dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
                }
                
                
                if (similarity > 0) {
                    
                    bookSimilarities.computeIfAbsent(bookId1, k -> new HashMap<>())
                            .put(bookId2, similarity);
                    bookSimilarities.computeIfAbsent(bookId2, k -> new HashMap<>())
                            .put(bookId1, similarity);
                }
            }
        }
        
        return bookSimilarities;
    }
    
    

    @Cacheable(value = "itemCFRecommendations", key = "#userId + '_' + #limit")
    public ListVO<RecommendationDTO> getItemCFRecommendations(Long userId, Integer limit) {
        return new ListVO<>(doGetItemCFRecommendations(userId, limit));
    }

    private List<RecommendationDTO> doGetItemCFRecommendations(Long userId, Integer limit) {
        
        checkUserExists(userId);
        
        
        Set<Long> interactedBookIds = getUserInteractedBookIds(userId);
        
        
        if (interactedBookIds.isEmpty()) {
            return Collections.emptyList();
        }
        
        
        Map<Long, Map<Long, Double>> bookSimilarities = calculateBookSimilarities();
        
        
        List<Rating> ratings = ratingMapper.selectList(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
        );
        
        List<BorrowRecord> borrows = borrowRecordMapper.selectList(
            new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
        );
        
        List<Collection> collections = collectionMapper.selectList(
            new LambdaQueryWrapper<Collection>()
                .eq(Collection::getUserId, userId)
        );
        
        
        Map<Long, Double> userBookInteractions = new HashMap<>();
        
        
        for (Rating rating : ratings) {
            userBookInteractions.put(rating.getBookId(), rating.getScore() * 0.6);
        }
        
        
        for (BorrowRecord borrow : borrows) {
            userBookInteractions.merge(borrow.getBookId(), 4.0 * 0.3, Double::sum);
        }
        
        
        for (Collection collection : collections) {
            userBookInteractions.merge(collection.getBookId(), 4.0 * 0.2, Double::sum);
        }
        
        
        List<UserBehavior> viewBehaviors = userBehaviorMapper.selectList(
            new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getBehaviorType, 1)
        );
        for (UserBehavior view : viewBehaviors) {
            userBookInteractions.merge(view.getBookId(), 3.0 * 0.1, Double::sum);
        }
        
        
        Map<Long, Double> bookScores = new HashMap<>();
        
        for (Map.Entry<Long, Double> entry : userBookInteractions.entrySet()) {
            Long bookId = entry.getKey();
            Double interaction = entry.getValue();
            
            
            Map<Long, Double> similarities = bookSimilarities.getOrDefault(bookId, Collections.emptyMap());
            
            
            for (Map.Entry<Long, Double> simEntry : similarities.entrySet()) {
                Long similarBookId = simEntry.getKey();
                Double similarity = simEntry.getValue();
                
                
                if (interactedBookIds.contains(similarBookId)) {
                    continue;
                }
                
                
                Book book = bookMapper.selectById(similarBookId);
                if (book == null || book.getStatus() != 1) {
                    continue;
                }
                
                
                double score = interaction * similarity;
                
                
                bookScores.merge(similarBookId, score, Double::sum);
            }
        }
        
        
        return buildRecommendationDTOs(bookScores, limit, RecommendationType.ITEM_CF.getValue());
    }
    
    

    private List<RecommendationDTO> getHotBookRecommendations(Long userId, Set<Long> excludeBookIds, int limit) {
        
        List<Book> hotBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1)
                .notIn(excludeBookIds.isEmpty() ? false : true, Book::getId, excludeBookIds)
                .orderByDesc(Book::getBorrowedCount, Book::getAvgScore)
                .last("LIMIT " + Math.max(limit * 2, 20)) 
        );
        
        
        Map<Long, Long> recentBorrowMap = new HashMap<>();
        List<Map<String, Object>> recentCounts = borrowRecordMapper.selectRecentBorrowCounts();
        for (Map<String, Object> map : recentCounts) {
            recentBorrowMap.put(((Number) map.get("bookId")).longValue(), ((Number) map.get("cnt")).longValue());
        }

        
        List<RecommendationDTO> recommendations = new ArrayList<>();
        
        for (int i = 0; i < hotBooks.size() && recommendations.size() < limit; i++) {
            Book book = hotBooks.get(i);
            
            RecommendationDTO dto = new RecommendationDTO();
            dto.setBookId(book.getId());
            dto.setTitle(book.getTitle());
            dto.setAuthor(book.getAuthor());
            dto.setCoverUrl(book.getCoverUrl());
            dto.setAvgScore(book.getAvgScore());
            
            
            int totalBorrow = book.getBorrowedCount() == null ? 0 : book.getBorrowedCount();
            long recentBorrow = recentBorrowMap.getOrDefault(book.getId(), 0L);
            double score = totalBorrow * 0.4 + recentBorrow * 0.6;
            dto.setRecommendationScore(new BigDecimal(score).setScale(4, RoundingMode.HALF_UP));
            
            dto.setRecommendationType(RecommendationType.HOT.getValue());
            dto.setRecommendationTypeDesc("热门推荐");
            
            recommendations.add(dto);
        }
        
        return recommendations;
    }
    
    

    private List<RecommendationDTO> getNewBookRecommendations(Long userId, Set<Long> excludeBookIds, int limit) {
        
        List<Book> newBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1)
                .notIn(excludeBookIds.isEmpty() ? false : true, Book::getId, excludeBookIds)
                .orderByDesc(Book::getCreateTime)
                .last("LIMIT " + Math.max(limit * 2, 20)) 
        );
        
        
        List<RecommendationDTO> recommendations = new ArrayList<>();
        
        for (int i = 0; i < newBooks.size() && recommendations.size() < limit; i++) {
            Book book = newBooks.get(i);
            
            RecommendationDTO dto = new RecommendationDTO();
            dto.setBookId(book.getId());
            dto.setTitle(book.getTitle());
            dto.setAuthor(book.getAuthor());
            dto.setCoverUrl(book.getCoverUrl());
            dto.setAvgScore(book.getAvgScore());
            
            
            double score = 1.0 - (double) i / newBooks.size();
            dto.setRecommendationScore(new BigDecimal(score).setScale(4, RoundingMode.HALF_UP));
            
            dto.setRecommendationType(RecommendationType.NEW.getValue());
            dto.setRecommendationTypeDesc("新书推荐");
            
            recommendations.add(dto);
        }
        
        return recommendations;
    }
    
    

    @Cacheable(value = "contentBasedRecommendations", key = "#userId + '_' + #limit")
    public ListVO<RecommendationDTO> getContentBasedRecommendations(Long userId, Integer limit) {
        return new ListVO<>(doGetContentBasedRecommendations(userId, limit));
    }

    private List<RecommendationDTO> doGetContentBasedRecommendations(Long userId, Integer limit) {
        
        checkUserExists(userId);
        
        
        Set<Long> interactedBookIds = getUserInteractedBookIds(userId);
        
        
        if (interactedBookIds.isEmpty()) {
            return Collections.emptyList();
        }
        
        
        List<Book> interactedBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .in(Book::getId, interactedBookIds)
        );
        
        
        Map<String, Integer> authorPreferences = new HashMap<>();
        Map<Long, Integer> categoryPreferences = new HashMap<>();
        Map<String, Integer> publisherPreferences = new HashMap<>();
        
        
        Map<Long, Integer> userRatings = new HashMap<>();
        List<Rating> ratings = ratingMapper.selectList(
            new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId)
        );
        for (Rating rating : ratings) {
            userRatings.put(rating.getBookId(), rating.getScore());
        }
        
        
        Map<Long, Integer> borrowCounts = new HashMap<>();
        List<BorrowRecord> borrows = borrowRecordMapper.selectList(
            new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
        );
        for (BorrowRecord borrow : borrows) {
            borrowCounts.merge(borrow.getBookId(), 1, Integer::sum);
        }
        
        
        Map<Long, Integer> viewCounts = new HashMap<>();
        List<UserBehavior> viewBehaviors = userBehaviorMapper.selectList(
            new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getBehaviorType, 1)
        );
        for (UserBehavior view : viewBehaviors) {
            viewCounts.merge(view.getBookId(), 1, Integer::sum);
        }
        
        
        for (Book book : interactedBooks) {
            
            int weight = 1;
            
            
            if (userRatings.containsKey(book.getId())) {
                weight = userRatings.get(book.getId());
            }
            
            
            if (borrowCounts.containsKey(book.getId())) {
                weight += borrowCounts.get(book.getId());
            }
            
            
            if (viewCounts.containsKey(book.getId())) {
                weight += (int)(viewCounts.get(book.getId()) * 0.5);
            }
            
            
            if (book.getAuthor() != null) {
                authorPreferences.merge(book.getAuthor(), weight, Integer::sum);
            }
            
            
            if (book.getCategoryId() != null) {
                categoryPreferences.merge(book.getCategoryId(), weight, Integer::sum);
            }
            
            
            if (book.getPublisher() != null) {
                publisherPreferences.merge(book.getPublisher(), weight, Integer::sum);
            }
        }
        
        
        List<String> topAuthors = authorPreferences.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        List<Long> topCategories = categoryPreferences.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        List<String> topPublishers = publisherPreferences.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        
        LambdaQueryWrapper<Book> queryWrapper = new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1) 
                .notIn(interactedBookIds.isEmpty() ? false : true, Book::getId, interactedBookIds);
        
        
        boolean hasCondition = false;
        
        if (!topAuthors.isEmpty()) {
            queryWrapper.or(w -> {
                for (String author : topAuthors) {
                    w.or().like(Book::getAuthor, author);
                }
            });
            hasCondition = true;
        }
        
        if (!topCategories.isEmpty()) {
            queryWrapper.or(w -> {
                for (Long categoryId : topCategories) {
                    w.or().eq(Book::getCategoryId, categoryId);
                }
            });
            hasCondition = true;
        }
        
        if (!topPublishers.isEmpty()) {
            queryWrapper.or(w -> {
                for (String publisher : topPublishers) {
                    w.or().like(Book::getPublisher, publisher);
                }
            });
            hasCondition = true;
        }
        
        
        if (!hasCondition) {
            return Collections.emptyList();
        }
        
        
        List<Book> candidateBooks = bookMapper.selectList(queryWrapper);
        
        
        Map<Long, Double> bookScores = new HashMap<>();
        
        for (Book book : candidateBooks) {
            double score = 0.0;
            
            
            if (book.getAuthor() != null) {
                for (String author : topAuthors) {
                    if (book.getAuthor().contains(author)) {
                        score += authorPreferences.getOrDefault(author, 0) * 0.4;
                        break;
                    }
                }
            }
            
            
            if (book.getCategoryId() != null) {
                if (topCategories.contains(book.getCategoryId())) {
                    score += categoryPreferences.getOrDefault(book.getCategoryId(), 0) * 0.4;
                }
            }
            
            
            if (book.getPublisher() != null) {
                for (String publisher : topPublishers) {
                    if (book.getPublisher().contains(publisher)) {
                        score += publisherPreferences.getOrDefault(publisher, 0) * 0.2;
                        break;
                    }
                }
            }
            
            
            if (book.getAvgScore() != null) {
                score *= (book.getAvgScore().doubleValue() / 5.0 + 0.5);
            }
            
            
            if (score > 0) {
                bookScores.put(book.getId(), score);
            }
        }
        
        
        return buildRecommendationDTOs(bookScores, limit, RecommendationType.CONTENT_BASED.getValue());
    }
    
    

    public List<RecommendationDTO> getHotRecommendations(Long userId, Integer limit) {
        
        Set<Long> excludeBookIds = new HashSet<>();
        if (userId != null) {
            excludeBookIds = getUserInteractedBookIds(userId);
        }
        
        
        List<Book> hotBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1)
                .notIn(excludeBookIds.isEmpty() ? false : true, Book::getId, excludeBookIds)
                .orderByDesc(Book::getBorrowedCount, Book::getAvgScore)
                .last("LIMIT " + Math.max(limit * 2, 20)) 
        );
        
        
        Map<Long, Long> recentBorrowMap = new HashMap<>();
        List<Map<String, Object>> recentCounts = borrowRecordMapper.selectRecentBorrowCounts();
        for (Map<String, Object> map : recentCounts) {
            recentBorrowMap.put(((Number) map.get("bookId")).longValue(), ((Number) map.get("cnt")).longValue());
        }
        
        
        Map<Long, Double> bookScores = new HashMap<>();
        
        for (int i = 0; i < hotBooks.size(); i++) {
            Book book = hotBooks.get(i);
            
            
            int totalBorrow = book.getBorrowedCount() == null ? 0 : book.getBorrowedCount();
            long recentBorrow = recentBorrowMap.getOrDefault(book.getId(), 0L);
            double score = totalBorrow * 0.4 + recentBorrow * 0.6;
            
            bookScores.put(book.getId(), score);
        }
        
        
        return buildRecommendationDTOs(bookScores, limit, RecommendationType.HOT.getValue());
    }
    
    

    public List<RecommendationDTO> getNewRecommendations(Long userId, Integer limit) {
        
        Set<Long> excludeBookIds = new HashSet<>();
        if (userId != null) {
            excludeBookIds = getUserInteractedBookIds(userId);
        }
        
        
        List<Book> newBooks = bookMapper.selectList(
            new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, 1)
                .notIn(excludeBookIds.isEmpty() ? false : true, Book::getId, excludeBookIds)
                .orderByDesc(Book::getCreateTime)
                .last("LIMIT " + Math.max(limit * 2, 20)) 
        );
        
        
        Map<Long, Double> bookScores = new HashMap<>();
        
        for (int i = 0; i < newBooks.size(); i++) {
            Book book = newBooks.get(i);
            
            
            double score = 1.0 - (double) i / newBooks.size();
            
            bookScores.put(book.getId(), score);
        }
        
        
        return buildRecommendationDTOs(bookScores, limit, RecommendationType.NEW.getValue());
    }
    
    

    public List<RecommendationDTO> getHybridRecommendations(Long userId, Integer limit) {
        
        checkUserExists(userId);
        
        
        Set<Long> interactedBookIds = getUserInteractedBookIds(userId);
        
        
        String segment = rfmService.getUserSegment(userId);
        
        double userCfRatio = 0.3, itemCfRatio = 0.25, contentRatio = 0.15, hotRatio = 0.2, newRatio = 0.1;
        if ("核心读者".equals(segment)) {
            userCfRatio = 0.4; itemCfRatio = 0.3; contentRatio = 0.2; hotRatio = 0.1; newRatio = 0.0;
        } else if ("活跃读者".equals(segment)) {
            userCfRatio = 0.3; itemCfRatio = 0.25; contentRatio = 0.15; hotRatio = 0.2; newRatio = 0.1;
        } else if ("沉睡读者".equals(segment)) {
            userCfRatio = 0.05; itemCfRatio = 0.05; contentRatio = 0.2; hotRatio = 0.4; newRatio = 0.3;
        } else if ("新用户".equals(segment)) {
            userCfRatio = 0.0; itemCfRatio = 0.0; contentRatio = 0.15; hotRatio = 0.6; newRatio = 0.25;
        } else {
            
            userCfRatio = 0.3; itemCfRatio = 0.25; contentRatio = 0.15; hotRatio = 0.2; newRatio = 0.1;
        }
        
        
        int userCfLimit = (int) Math.ceil(limit * userCfRatio);
        int itemCfLimit = (int) Math.ceil(limit * itemCfRatio);
        int contentBasedLimit = (int) Math.ceil(limit * contentRatio);
        int hotLimit = (int) Math.ceil(limit * hotRatio);
        int newLimit = (int) Math.ceil(limit * newRatio);
        
        List<RecommendationDTO> result = new ArrayList<>();
        
        if (userCfLimit > 0 && !interactedBookIds.isEmpty()) {
            result.addAll(doGetUserCFRecommendations(userId, userCfLimit));
        }
        if (itemCfLimit > 0 && !interactedBookIds.isEmpty()) {
            result.addAll(doGetItemCFRecommendations(userId, itemCfLimit));
        }
        if (contentBasedLimit > 0 && !interactedBookIds.isEmpty()) {
            result.addAll(doGetContentBasedRecommendations(userId, contentBasedLimit));
        }
        
        
        if (hotLimit > 0) result.addAll(getHotRecommendations(userId, hotLimit));
        if (newLimit > 0) result.addAll(getNewRecommendations(userId, newLimit));

        
        Map<Long, RecommendationDTO> uniqueMap = new LinkedHashMap<>();
        for (RecommendationDTO dto : result) {
            uniqueMap.putIfAbsent(dto.getBookId(), dto);
        }
        result = new ArrayList<>(uniqueMap.values());

        
        if (result.size() < limit) {
            Set<Long> excludeBookIds = new HashSet<>(interactedBookIds);
            excludeBookIds.addAll(result.stream().map(RecommendationDTO::getBookId).collect(Collectors.toSet()));
            
            int need = limit - result.size();
            List<RecommendationDTO> moreHot = getHotRecommendations(userId, need + 20); 
            for (RecommendationDTO dto : moreHot) {
                if (!excludeBookIds.contains(dto.getBookId())) {
                    result.add(dto);
                    excludeBookIds.add(dto.getBookId());
                    if (result.size() >= limit) break;
                }
            }
        }
        
        
        
        Map<Long, Long> recentBorrowMap = new HashMap<>();
        List<Map<String, Object>> recentCounts = borrowRecordMapper.selectRecentBorrowCounts();
        for (Map<String, Object> map : recentCounts) {
            recentBorrowMap.put(((Number) map.get("bookId")).longValue(), ((Number) map.get("cnt")).longValue());
        }
        
        
        Set<Long> resultBookIds = result.stream().map(RecommendationDTO::getBookId).collect(Collectors.toSet());
        Map<Long, Integer> totalBorrowMap = new HashMap<>();
        if (!resultBookIds.isEmpty()) {
            List<Book> books = bookMapper.selectList(new LambdaQueryWrapper<Book>().in(Book::getId, resultBookIds).select(Book::getId, Book::getBorrowedCount));
            for (Book b : books) {
                totalBorrowMap.put(b.getId(), b.getBorrowedCount() == null ? 0 : b.getBorrowedCount());
            }
        }
        
        
        double maxHotScore = 1.0;
        Map<Long, Double> hotScoreMap = new HashMap<>();
        for (Long bId : resultBookIds) {
            int total = totalBorrowMap.getOrDefault(bId, 0);
            long recent = recentBorrowMap.getOrDefault(bId, 0L);
            double hs = total * 0.4 + recent * 0.6;
            hotScoreMap.put(bId, hs);
            if (hs > maxHotScore) maxHotScore = hs;
        }
        
        
        for (RecommendationDTO dto : result) {
            double originalScore = dto.getRecommendationScore() != null ? dto.getRecommendationScore().doubleValue() : 0.0;
            double hs = hotScoreMap.getOrDefault(dto.getBookId(), 0.0);
            double normalized = hs / maxHotScore;
            double finalScore = originalScore * 0.7 + normalized * 0.3;
            dto.setRecommendationScore(new BigDecimal(finalScore).setScale(4, RoundingMode.HALF_UP));
        }

        
        result.sort((a, b) -> b.getRecommendationScore().compareTo(a.getRecommendationScore()));
        
        
        return result.size() > limit ? new ArrayList<>(result.subList(0, limit)) : result;
    }
    
    

    public List<RecommendationDTO> getSimilarBookRecommendations(Long bookId, Long userId, Integer limit) {
        
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new ServiceException("图书不存在");
        }
        
        
        Set<Long> excludeBookIds = new HashSet<>();
        excludeBookIds.add(bookId); 
        
        if (userId != null) {
            excludeBookIds.addAll(getUserInteractedBookIds(userId));
        }
        
        
        Map<Long, Double> bookScores = new HashMap<>();
        
        
        if (book.getCategoryId() != null) {
            List<Book> sameCategories = bookMapper.selectList(
                new LambdaQueryWrapper<Book>()
                    .eq(Book::getStatus, 1)
                    .eq(Book::getCategoryId, book.getCategoryId())
                    .ne(Book::getId, bookId)
                    .notIn(excludeBookIds.size() > 1 ? true : false, Book::getId, excludeBookIds)
                    .orderByDesc(Book::getAvgScore)
                    .last("LIMIT 20")
            );
            
            for (int i = 0; i < sameCategories.size(); i++) {
                Book similarBook = sameCategories.get(i);
                double score = 0.4 * (1.0 - (double) i / sameCategories.size());
                if (similarBook.getAvgScore() != null) {
                    score *= (similarBook.getAvgScore().doubleValue() / 5.0 + 0.5); 
                }
                bookScores.put(similarBook.getId(), score);
            }
        }
        
        
        if (book.getAuthor() != null) {
            List<Book> sameAuthor = bookMapper.selectList(
                new LambdaQueryWrapper<Book>()
                    .eq(Book::getStatus, 1)
                    .like(Book::getAuthor, book.getAuthor())
                    .ne(Book::getId, bookId)
                    .notIn(excludeBookIds.size() > 1 ? true : false, Book::getId, excludeBookIds)
                    .orderByDesc(Book::getAvgScore)
                    .last("LIMIT 10")
            );
            
            for (int i = 0; i < sameAuthor.size(); i++) {
                Book similarBook = sameAuthor.get(i);
                double score = 0.3 * (1.0 - (double) i / sameAuthor.size());
                if (similarBook.getAvgScore() != null) {
                    score *= (similarBook.getAvgScore().doubleValue() / 5.0 + 0.5);
                }
                
                bookScores.merge(similarBook.getId(), score, Double::sum);
            }
        }
        
        
        if (book.getPublisher() != null) {
            List<Book> samePublisher = bookMapper.selectList(
                new LambdaQueryWrapper<Book>()
                    .eq(Book::getStatus, 1)
                    .like(Book::getPublisher, book.getPublisher())
                    .ne(Book::getId, bookId)
                    .notIn(excludeBookIds.size() > 1 ? true : false, Book::getId, excludeBookIds)
                    .orderByDesc(Book::getAvgScore)
                    .last("LIMIT 10")
            );
            
            for (int i = 0; i < samePublisher.size(); i++) {
                Book similarBook = samePublisher.get(i);
                double score = 0.15 * (1.0 - (double) i / samePublisher.size());
                if (similarBook.getAvgScore() != null) {
                    score *= (similarBook.getAvgScore().doubleValue() / 5.0 + 0.5);
                }
                
                bookScores.merge(similarBook.getId(), score, Double::sum);
            }
        }
        
        
        Map<Long, Map<Long, Double>> bookSimilarities = calculateBookSimilarities();
        Map<Long, Double> similarBooks = bookSimilarities.getOrDefault(bookId, new HashMap<>());
        
        for (Map.Entry<Long, Double> entry : similarBooks.entrySet()) {
            Long similarBookId = entry.getKey();
            Double similarity = entry.getValue();
            
            
            if (excludeBookIds.contains(similarBookId)) {
                continue;
            }
            
            
            bookScores.merge(similarBookId, 0.15 * similarity, Double::sum);
        }
        
        
        if (bookScores.size() < limit && book.getCategoryId() != null) {
            
            Set<Long> scoredBookIds = new HashSet<>(bookScores.keySet());
            scoredBookIds.addAll(excludeBookIds);
            
            List<Book> popularBooks = bookMapper.selectList(
                new LambdaQueryWrapper<Book>()
                    .eq(Book::getStatus, 1)
                    .eq(Book::getCategoryId, book.getCategoryId())
                    .notIn(scoredBookIds.isEmpty() ? false : true, Book::getId, scoredBookIds)
                    .orderByDesc(Book::getBorrowedCount, Book::getAvgScore)
                    .last("LIMIT " + (limit - bookScores.size()))
            );
            
            for (int i = 0; i < popularBooks.size(); i++) {
                Book popularBook = popularBooks.get(i);
                double score = 0.1 * (1.0 - (double) i / popularBooks.size());
                if (popularBook.getAvgScore() != null) {
                    score *= (popularBook.getAvgScore().doubleValue() / 5.0 + 0.5);
                }
                bookScores.put(popularBook.getId(), score);
            }
        }
        
        
        class SimilarBookRecommendationType {
            public static final int VALUE = 6;
            public static final String DESC = "相似图书";
        }
        
        
        return buildRecommendationDTOs(bookScores, limit, SimilarBookRecommendationType.VALUE)
                .stream()
                .peek(dto -> dto.setRecommendationTypeDesc(SimilarBookRecommendationType.DESC))
                .collect(Collectors.toList());
    }
} 