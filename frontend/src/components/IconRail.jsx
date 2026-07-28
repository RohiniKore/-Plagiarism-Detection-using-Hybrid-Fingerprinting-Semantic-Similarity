const ITEMS = [
  { id: "scores", icon: "📊", label: "Scores" },
  { id: "matches", icon: "🔍", label: "Matches" },
  { id: "ai", icon: "🤖", label: "AI Detection" },
  { id: "grammar", icon: "✓", label: "Grammar" },
];

export default function IconRail({ active, onSelect, matchCount }) {
  return (
    <nav className="icon-rail">
      {ITEMS.map((item) => (
        <button
          key={item.id}
          className={`icon-rail-item${active === item.id ? " active" : ""}`}
          onClick={() => onSelect(item.id)}
          title={item.label}
        >
          <span className="icon-rail-glyph">{item.icon}</span>
          {item.id === "matches" && matchCount > 0 && (
            <span className="icon-rail-badge">{matchCount}</span>
          )}
        </button>
      ))}
    </nav>
  );
}
