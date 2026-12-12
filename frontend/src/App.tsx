import "./App.css";
import "primeicons/primeicons.css";

import { useStore, type Stream } from "./store.ts";

export function OnlineStreams() {
  const { online } = useStore();
  return online.length ? (
      <div className="rows">
        {online.map((stream) => (
          <Streamer key={stream.user_id} stream={stream} />
        ))}
        </div>
  ) : null;
}

export function OfflineStreams() {
  const { offline } = useStore();
  return offline.length ? (
    <div className="rows offline">
        {offline.map((stream) => (
          <Streamer key={stream.user_id} stream={stream} />
        ))}
        </div>
  ) : null;
}

function Streamer(props: { stream: Stream }) {
  return (
    <a target="_blank" href={`https://twitch.tv/${props.stream.user_login}`}>
      <div className="row">
        <img src={props.stream.profile_image_url} alt={props.stream.display_name} />
        {props.stream.display_name}
      </div>
    </a>
  );
}
function App() {

  return (
    <>
        <div>
        <h1>Jake and Badcop's Charity Event</h1>
        <p>We are playing Minecraft to raise money for <a href="https://gamersoutreach.org/">Gamers Outreach</a>!</p>
          <p>Donate here to cause chaos during the event: <a href="https://tiltify.com/@jakecreatesstuff/fundraiser-for-jolly-jamboree-2026">Jolly Jamboree 2026 on Tiltify</a></p>
        <h2>Streamers Live Now</h2>
        <div className="rows">
        <OnlineStreams />
        </div>
        <h2>Other Streamers Involved</h2>
        <div className="rows">
        <OfflineStreams />
        </div>
        </div>
    </>
  );
}

export default App;
