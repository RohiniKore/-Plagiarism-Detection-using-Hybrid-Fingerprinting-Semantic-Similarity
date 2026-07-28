import { useEffect, useState } from "react";
import IconRail from "./IconRail.jsx";
import MatchCard from "./MatchCard.jsx";
import GrammarIssueCard from "./GrammarIssueCard.jsx";
import { getGrammarIssues } from "../api.js";

const TAB_LABELS = { scores: "Scores", matches: "Matches", ai: "AI Detection", grammar: "Grammar" };

function ScoreBar({ label, score }) {
  const percent = Math.round(score * 100);
  return (
    <div className="score-row">
      <span className="score-label">{label}</span>
      <div className="score-bar-track">
        <div className="score-bar-fill" style={{ width: `${percent}%` }} />
      </div>
      <span className="score-value">{percent}%</span>
    </div>
  );
}

function AiLikelihoodBar({ label, score }) {
  if (score === null || score === undefined) {
    return (
      <div className="score-row">
        <span className="score-label">{label}</span>
        <span className="empty-state">not available</span>
      </div>
    );
  }
  const percent = Math.round(score * 100);
  return (
    <div className="score-row">
      <span className="score-label">{label}</span>
      <div className="score-bar-track">
        <div className="score-bar-fill ai-bar-fill" style={{ width: `${percent}%` }} />
      </div>
      <span className="score-value">{percent}%</span>
    </div>
  );
}

export default function Sidebar({ result, matches, activeMatchIndex, onSelectMatch }) {
  const [tab, setTab] = useState(matches.length > 0 ? "matches" : "scores");
  const [grammarIssues, setGrammarIssues] = useState(null);
  const [grammarError, setGrammarError] = useState(null);
  const [grammarLoading, setGrammarLoading] = useState(false);
  const sortedMatches = [...matches].sort((a, b) => b.similarity - a.similarity);

  useEffect(() => {
    if (tab !== "grammar" || grammarIssues !== null || grammarLoading) return;
    setGrammarLoading(true);
    getGrammarIssues(result.sourceDocumentId)
      .then(setGrammarIssues)
      .catch((e) => setGrammarError(e.message))
      .finally(() => setGrammarLoading(false));
  }, [tab, result.sourceDocumentId]);

  return (
    <aside className="sidebar">
      <div className="sidebar-content">
        <h3 className="sidebar-panel-title">
          {TAB_LABELS[tab]}
          {tab === "matches" && matches.length > 0 && <span className="tab-count">{matches.length}</span>}
        </h3>

      {tab === "scores" && (
        <div className="tab-panel">
          <ScoreBar label="Syntactic (Winnowing)" score={result.syntacticScore} />
          <ScoreBar label="Semantic (Embeddings)" score={result.semanticScore} />
          <ScoreBar label={`Hybrid (α = ${result.alphaUsed})`} score={result.hybridScore} />

          <details>
            <summary>Syntactic detail</summary>
            <ul>
              <li>Matched fingerprints: {result.syntacticDetail.matchedFingerprints}</li>
              <li>Fingerprints in source: {result.syntacticDetail.fingerprintCountA}</li>
              <li>Fingerprints in target: {result.syntacticDetail.fingerprintCountB}</li>
            </ul>
          </details>
        </div>
      )}

      {tab === "matches" && (
        <div className="tab-panel match-list">
          {sortedMatches.length === 0 && <p className="empty-state">No flagged sentence matches.</p>}
          {sortedMatches.map((match) => {
            const index = matches.indexOf(match);
            return (
              <MatchCard
                key={index}
                match={match}
                index={index}
                active={index === activeMatchIndex}
                onSelect={onSelectMatch}
              />
            );
          })}
        </div>
      )}

      {tab === "ai" && (
        <div className="tab-panel">
          <AiLikelihoodBar label="Document A" score={result.sourceAiLikelihood} />
          <AiLikelihoodBar label="Document B" score={result.targetAiLikelihood} />
          <p className="disclaimer">
            Backed by a RoBERTa classifier trained on human-vs-ChatGPT text (falls back to a
            local sentence-uniformity/stock-phrase heuristic if the model service is
            unreachable). It generalizes reasonably to other LLMs but wasn't trained
            specifically on Gemini/Claude output, can't identify which tool (if any) was used,
            and isn't a certified AI-detector — treat a high score as worth a second look, not
            proof.
          </p>
        </div>
      )}

      {tab === "grammar" && (
        <div className="tab-panel match-list">
          <p className="grammar-target-label">Checking Document A</p>
          {grammarLoading && <p className="empty-state">Checking grammar…</p>}
          {grammarError && <p className="error">{grammarError}</p>}
          {grammarIssues && grammarIssues.length === 0 && (
            <p className="empty-state">No issues found.</p>
          )}
          {grammarIssues?.map((issue, i) => <GrammarIssueCard key={i} issue={issue} />)}
        </div>
      )}

      </div>

      <IconRail active={tab} onSelect={setTab} matchCount={matches.length} />
    </aside>
  );
}
