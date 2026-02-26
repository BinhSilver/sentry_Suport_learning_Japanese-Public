package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.FeedbackVote;
import com.mycompany.sentry.entity.Feedback;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FeedbackVoteRepository extends JpaRepository<FeedbackVote, Integer> {

    Optional<FeedbackVote> findByFeedbackAndUser(Feedback feedback, User user);

    void deleteByFeedbackAndUser(Feedback feedback, User user);
}
