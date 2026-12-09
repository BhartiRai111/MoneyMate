package com.moneymate.tag.service;

import com.moneymate.common.exception.ApiException;
import com.moneymate.tag.dto.TagRequest;
import com.moneymate.tag.dto.TagResponse;
import com.moneymate.tag.entity.Tag;
import com.moneymate.tag.entity.TransactionTag;
import com.moneymate.tag.repository.TagRepository;
import com.moneymate.tag.repository.TransactionTagRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TagService {

    public static final int MAX_TAGS_PER_TRANSACTION = 10;

    private final TagRepository tagRepository;
    private final TransactionTagRepository linkRepository;

    public TagService(TagRepository tagRepository, TransactionTagRepository linkRepository) {
        this.tagRepository = tagRepository;
        this.linkRepository = linkRepository;
    }

    @Transactional(readOnly = true)
    public List<TagResponse> list(Long userId) {
        List<Tag> tags = tagRepository.findByUserIdOrderByNameAsc(userId);
        Map<Long, Long> counts = new HashMap<>();
        if (!tags.isEmpty()) {
            linkRepository.countByTag(tags.stream().map(Tag::getId).toList())
                    .forEach(row -> counts.put((Long) row[0], (Long) row[1]));
        }
        return tags.stream().map(t -> TagResponse.from(t, counts.getOrDefault(t.getId(), 0L))).toList();
    }

    @Transactional
    public TagResponse create(Long userId, TagRequest request) {
        String name = request.name().trim();
        if (tagRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw duplicate();
        }
        Tag tag = new Tag();
        tag.setUserId(userId);
        tag.setName(name);
        tag.setColor(request.color());
        return TagResponse.from(tagRepository.save(tag), 0);
    }

    @Transactional
    public TagResponse update(Long userId, Long id, TagRequest request) {
        Tag tag = load(userId, id);
        String name = request.name().trim();
        if (tagRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, id)) {
            throw duplicate();
        }
        tag.setName(name);
        tag.setColor(request.color());
        return list(userId).stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow();
    }

    /** The database removes the tag from its transactions (the transactions themselves stay). */
    @Transactional
    public void delete(Long userId, Long id) {
        tagRepository.delete(load(userId, id));
    }

    // ---- used by the transaction module ----

    /** Throws unless all tags exist, belong to the user, and are at most MAX_TAGS_PER_TRANSACTION different ones. */
    @Transactional(readOnly = true)
    public void requireOwned(Long userId, Collection<Long> tagIds) {
        Set<Long> ids = new LinkedHashSet<>(tagIds);
        if (ids.size() > MAX_TAGS_PER_TRANSACTION) {
            throw ApiException.badRequest("TOO_MANY_TAGS", "A transaction can have at most " + MAX_TAGS_PER_TRANSACTION + " tags.");
        }
        if (tagRepository.findByUserIdAndIdIn(userId, ids).size() != ids.size()) {
            throw ApiException.badRequest("INVALID_TAG", "One of the tags does not exist.");
        }
    }

    /** Replaces all tags of a transaction. Call requireOwned first. */
    @Transactional
    public void setTags(Long transactionId, Collection<Long> tagIds) {
        linkRepository.deleteForTransaction(transactionId);
        new LinkedHashSet<>(tagIds).forEach(tagId -> linkRepository.save(new TransactionTag(transactionId, tagId)));
    }

    /** Tags of many transactions at once: transaction id → tags. Transactions without tags are missing from the map. */
    @Transactional(readOnly = true)
    public Map<Long, List<Tag>> tagsOf(Long userId, Collection<Long> transactionIds) {
        if (transactionIds.isEmpty()) {
            return Map.of();
        }
        List<TransactionTag> links = linkRepository.findForTransactions(transactionIds);
        Map<Long, Tag> tags = findByIds(userId, links.stream().map(l -> l.getId().tagId()).collect(Collectors.toSet()));
        Map<Long, List<Tag>> result = new HashMap<>();
        for (TransactionTag link : links) {
            Tag tag = tags.get(link.getId().tagId());
            if (tag != null) {
                result.computeIfAbsent(link.getId().transactionId(), k -> new java.util.ArrayList<>()).add(tag);
            }
        }
        result.values().forEach(list -> list.sort(java.util.Comparator.comparing(t -> t.getName().toLowerCase())));
        return result;
    }

    @Transactional(readOnly = true)
    public Map<Long, Tag> findByIds(Long userId, Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return tagRepository.findByUserIdAndIdIn(userId, ids).stream().collect(Collectors.toMap(Tag::getId, Function.identity()));
    }

    /** Ids of the user's transactions that carry the tag. The tag must belong to the user. */
    @Transactional(readOnly = true)
    public List<Long> transactionIdsWithTag(Long userId, Long tagId) {
        return tagRepository.findByIdAndUserId(tagId, userId).map(t -> linkRepository.findTransactionIds(tagId)).orElse(List.of());
    }

    private Tag load(Long userId, Long id) {
        return tagRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("TAG_NOT_FOUND", "Tag not found."));
    }

    private static ApiException duplicate() {
        return ApiException.conflict("TAG_EXISTS", "A tag with this name already exists.");
    }
}
