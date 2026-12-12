import "./App.css";
import "primeicons/primeicons.css";

import { useStore, type Stream } from "./store.ts";

export function TwitchIcons() {
  const { online, offline } = useStore();
  return online.length ? (
    <footer>
      Live Now
      <div>
        {online.map((stream) => (
          <Streamer key={stream.user_id} stream={stream} />
        ))}
      </div>
    </footer>
  ) : null;
}

function Streamer(props: { stream: Stream }) {
  return (
    <a target="_blank" href={`https://twitch.tv/${props.stream.user_login}`}>
      <div className="twitch-avatar">
        <img src={props.stream.profile_image_url} alt={props.stream.display_name} />
      </div>
    </a>
  );
}
function App() {

  return (
    <>
        <div>
        <TwitchIcons />
        </div>
    </>
  );
}

export default App;
