function sentenceClassName(match) {
  if (!match) return "sentence";
  const typeClass = match.matchType === "VERBATIM" ? "match-verbatim" : "match-paraphrase";
  return `sentence ${typeClass}${match.cited ? " match-cited" : ""}`;
}

export default function DocumentViewer({ sentences, matches, activeMatchIndex, onSelectMatch }) {
  if (!sentences || sentences.length === 0) return null;

  const matchByIndex = new Map();
  matches.forEach((match, matchIdx) => {
    matchByIndex.set(match.sentenceAIndex, matchIdx);
  });

  return (
    <div className="doc-viewer" id="doc-viewer">
      <h3 className="doc-viewer-title">Document A</h3>
      <p className="doc-viewer-text">
        {sentences.map((sentence, i) => {
          const matchIdx = matchByIndex.get(i);
          const match = matchIdx !== undefined ? matches[matchIdx] : null;
          return (
            <span
              key={i}
              id={`sent-${i}`}
              className={sentenceClassName(match) + (matchIdx === activeMatchIndex ? " active" : "")}
              onClick={match ? () => onSelectMatch(matchIdx) : undefined}
            >
              {sentence}{" "}
            </span>
          );
        })}
      </p>
    </div>
  );
}
