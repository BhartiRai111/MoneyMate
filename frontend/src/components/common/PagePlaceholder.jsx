export default function PagePlaceholder({ title, phase }) {
  return (
    <div>
      <h1 className="text-2xl font-semibold">{title}</h1>
      <p className="mt-2 text-sm text-muted-foreground">Coming in {phase}.</p>
    </div>
  )
}
