export function Footer() {
  return (
    <footer className="border-line border-t">
      <div className="wrap text-muted flex flex-wrap justify-between gap-x-8 gap-y-2 py-8 text-base">
        <p>SkyRoute, a portfolio project by Aryan. No real flights are sold here.</p>
        <a
          href="https://github.com/aryanghugare/SkyRoute"
          className="text-sky font-bold underline-offset-4 hover:underline"
        >
          Source code on GitHub
        </a>
      </div>
    </footer>
  )
}
