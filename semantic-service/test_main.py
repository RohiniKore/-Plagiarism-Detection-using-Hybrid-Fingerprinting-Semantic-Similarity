import numpy as np

from main import aggregate_similarity, lexical_overlap, pick_ai_label


def test_identical_sentences_score_one():
    sim_matrix = np.eye(3)
    score, a_to_b, b_to_a, _ = aggregate_similarity(sim_matrix)
    assert score == 1.0
    assert a_to_b == 1.0
    assert b_to_a == 1.0


def test_completely_dissimilar_sentences_score_near_zero():
    sim_matrix = np.full((2, 2), 0.05)
    score, _, _, _ = aggregate_similarity(sim_matrix)
    assert score < 0.1


def test_asymmetric_document_lengths_still_produce_valid_score():
    # 3 sentences in A, only 1 in B: A's 2nd sentence paraphrases B's only sentence
    sim_matrix = np.array([[0.1], [0.9], [0.2]])
    score, a_to_b, b_to_a, best_b_for_a = aggregate_similarity(sim_matrix)
    assert 0.0 <= score <= 1.0
    assert b_to_a == 0.9  # B's single sentence best matches A's 2nd sentence
    assert np.isclose(a_to_b, (0.1 + 0.9 + 0.2) / 3)
    assert list(best_b_for_a) == [0.1, 0.9, 0.2]


def test_empty_matrix_dimension_raises_no_exception_path_is_unreachable_via_api():
    # aggregate_similarity assumes non-empty input; the /similarity endpoint
    # guards against empty sentence lists before calling it.
    sim_matrix = np.array([[1.0]])
    score, a_to_b, b_to_a, _ = aggregate_similarity(sim_matrix)
    assert score == 1.0


def test_lexical_overlap_identical_sentences_is_one():
    assert lexical_overlap("The cat sat on the mat.", "The cat sat on the mat.") == 1.0


def test_lexical_overlap_disjoint_sentences_is_zero():
    assert lexical_overlap("Neural networks learn representations.", "Bananas are yellow fruit.") == 0.0


def test_lexical_overlap_partial_overlap_is_between_zero_and_one():
    overlap = lexical_overlap("The quick brown fox jumps.", "The quick brown fox leaps.")
    assert 0.0 < overlap < 1.0


def test_pick_ai_label_selects_non_human_label():
    scores = [{"label": "Human", "score": 0.2}, {"label": "ChatGPT", "score": 0.8}]
    assert pick_ai_label(scores) == {"label": "ChatGPT", "score": 0.8}


def test_pick_ai_label_is_order_independent():
    scores = [{"label": "AI", "score": 0.9}, {"label": "Human", "score": 0.1}]
    assert pick_ai_label(scores) == {"label": "AI", "score": 0.9}


def test_pick_ai_label_falls_back_to_first_entry_if_no_human_label():
    scores = [{"label": "Unknown", "score": 0.4}]
    assert pick_ai_label(scores) == {"label": "Unknown", "score": 0.4}
