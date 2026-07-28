export default function MatchCard({ match, index, active, onSelect }) {
  const percent = Math.round(match.similarity * 100);
  const typeClass = match.matchType === "VERBATIM" ? "pill-verbatim" : "pill-paraphrase";
  const typeLabel = match.matchType === "VERBATIM" ? "Verbatim" : "Paraphrase";

  return (
    <div
      id={`match-${index}`}
      className={`match-card${active ? " active" : ""}`}
      onClick={() => onSelect(index)}
    >
      <div className="match-card-header">
        <span className={`pill ${typeClass}`}>{typeLabel}</span>
        {match.cited && <span className="pill pill-cited">Cited</span>}
        <span className="match-card-percent">{percent}%</span>
      </div>
      <p className="match-a">A: {match.sentenceA}</p>
      <p className="match-b">B: {match.bestMatchB}</p>
    </div>
  );
}
