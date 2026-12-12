import { create } from "zustand";
import { produce } from "immer";
import { combine } from "zustand/middleware";

export interface Stream {
  user_id: string;
  user_login: string;
  display_name: string;
  profile_image_url: string;
}

export interface Data {
  online: Stream[];
  offline: Stream[];
}

let timer: ReturnType<typeof setInterval>;

function shuffle<T>(array: Array<T>) {
  for (let i = array.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [array[i], array[j]] = [array[j], array[i]];
  }
}

const initial = { online: [] as Stream[], offline: [] as Stream[] };
export const useStore = create<Data>((set) => {
  const fetchData = async () => {
    const res = await fetch(`https://event.badcop.games/api/streams`);
    const data = (await res.json()) as Data;
    console.log(data);
    const { online, offline } = data;
    shuffle<any>(online);
    shuffle<any>(offline);
    set({ online, offline });
  };

  fetchData();
  // setInterval(fetchData, 1000 * 60);
  return initial;
});
